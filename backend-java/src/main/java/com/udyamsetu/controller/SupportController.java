package com.udyamsetu.controller;

import com.udyamsetu.config.UdyamProperties;
import com.udyamsetu.dto.common.ApiResponse;
import com.udyamsetu.dto.support.SupportDtos.*;
import com.udyamsetu.entity.*;
import com.udyamsetu.repository.SupportTicketRepository;
import com.udyamsetu.security.UserPrincipal;
import com.udyamsetu.web.exception.ApiException;
import jakarta.validation.Valid;
import java.time.Instant;
import java.time.Year;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/support")
public class SupportController {
    private final SupportTicketRepository tickets;
    private final UdyamProperties properties;
    public SupportController(SupportTicketRepository tickets,UdyamProperties properties){this.tickets=tickets;this.properties=properties;}

    private void requireUser(UserPrincipal p){ if(p==null) throw new ApiException(HttpStatus.UNAUTHORIZED,"HTTP_ERROR","Authentication is required",null,null);}
    private void requireAdmin(UserPrincipal p){
        requireUser(p);
        if(!properties.getSupportAdminEmails().contains(p.user().getEmail().toLowerCase(Locale.ROOT)))
            throw new ApiException(HttpStatus.FORBIDDEN,"HTTP_ERROR","Administrator access required",null,null);
    }

    @PostMapping("/tickets")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ApiResponse<Ticket> create(@Valid @RequestBody CreateRequest r,@AuthenticationPrincipal UserPrincipal p){
        requireUser(p);
        SupportTicketEntity t=new SupportTicketEntity();
        t.setUserId(p.user().getId()); t.setSubject(r.subject().trim()); t.setCategory(r.category());
        t.setDescription(r.description().trim()); t.setPriority(r.priority()==null?"medium":r.priority());
        t.setStatus("open"); t.setReferenceNumber("PENDING");
        tickets.saveAndFlush(t);
        t.setReferenceNumber("UDY-"+Year.now().getValue()+"-"+String.format("%05d",t.getSequenceNumber()));
        SupportTicketActivityEntity activity=new SupportTicketActivityEntity();
        activity.setTicket(t); activity.setActorUserId(p.user().getId()); activity.setActorType("user");
        activity.setEventType("created"); t.getActivities().add(activity);
        tickets.save(t);
        return ApiResponse.ok(Ticket.from(t));
    }

    @GetMapping("/tickets")
    public ApiResponse<TicketPage> mine(@AuthenticationPrincipal UserPrincipal p,
            @RequestParam(defaultValue="20") int limit,@RequestParam(defaultValue="0") int offset,
            @RequestParam(required=false) String reference){
        requireUser(p); limit=Math.min(100,Math.max(1,limit)); offset=Math.max(0,offset);
        List<SupportTicketEntity> all=tickets.findAll().stream().filter(t->t.getUserId().equals(p.user().getId()))
                .filter(t->reference==null||t.getReferenceNumber().toLowerCase(Locale.ROOT).contains(reference.toLowerCase(Locale.ROOT)))
                .sorted(Comparator.comparing(SupportTicketEntity::getCreatedAt).reversed()).toList();
        int to=Math.min(offset+limit,all.size());
        List<Ticket> items=offset<all.size()?all.subList(offset,to).stream().map(Ticket::from).toList():List.of();
        return ApiResponse.ok(new TicketPage(items,all.size(),limit,offset));
    }

    @GetMapping("/tickets/{reference}")
    public ApiResponse<Ticket> detail(@PathVariable String reference,@AuthenticationPrincipal UserPrincipal p){
        requireUser(p);
        SupportTicketEntity t=tickets.findByUserIdAndReferenceNumber(p.user().getId(),reference)
                .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"HTTP_ERROR","Support ticket not found",null,null));
        return ApiResponse.ok(Ticket.from(t));
    }

    @GetMapping("/admin/tickets")
    public ApiResponse<TicketListPage> adminList(@AuthenticationPrincipal UserPrincipal p,
            @RequestParam(defaultValue="20") int limit,@RequestParam(defaultValue="0") int offset,
            @RequestParam(required=false) String search,@RequestParam(required=false) String status,
            @RequestParam(required=false) String category,@RequestParam(required=false) String priority){
        requireAdmin(p); limit=Math.min(100,Math.max(1,limit)); offset=Math.max(0,offset);
        List<SupportTicketEntity> all=tickets.findAll().stream()
                .filter(t->status==null||t.getStatus().equals(status)).filter(t->category==null||t.getCategory().equals(category))
                .filter(t->priority==null||t.getPriority().equals(priority))
                .filter(t->search==null||t.getSubject().toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))||
                        t.getReferenceNumber().toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT)))
                .sorted(Comparator.comparing(SupportTicketEntity::getCreatedAt).reversed()).toList();
        int to=Math.min(offset+limit,all.size());
        List<Ticket> items=offset<all.size()?all.subList(offset,to).stream().map(Ticket::from).toList():List.of();
        return ApiResponse.ok(new TicketListPage(items,all.size(),limit,offset));
    }

    @PatchMapping("/admin/tickets/{reference}")
    @Transactional
    public ApiResponse<Ticket> update(@PathVariable String reference,@Valid @RequestBody AdminUpdate r,
            @AuthenticationPrincipal UserPrincipal p){
        requireAdmin(p);
        SupportTicketEntity t=tickets.findByReferenceNumberForUpdate(reference)
                .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"HTTP_ERROR","Support ticket not found",null,null));
        String oldStatus=t.getStatus(),oldPriority=t.getPriority();
        if(r.status()!=null&&t.getStatus().equals(r.status())){}
        if(r.status()!=null&&!t.getStatus().equals(r.status())){
            SupportTicketActivityEntity a=new SupportTicketActivityEntity();a.setTicket(t);a.setActorUserId(p.user().getId());a.setActorType("admin");
            a.setEventType("status_changed");a.setFromStatus(oldStatus);a.setToStatus(r.status());t.getActivities().add(a);t.setStatus(r.status());
        }
        if(r.priority()!=null&&!t.getPriority().equals(r.priority())){
            SupportTicketActivityEntity a=new SupportTicketActivityEntity();a.setTicket(t);a.setActorUserId(p.user().getId());a.setActorType("admin");
            a.setEventType("priority_changed");a.setFromPriority(oldPriority);a.setToPriority(r.priority());t.getActivities().add(a);t.setPriority(r.priority());
        }
        if(r.response()!=null&&!r.response().isBlank()){
            SupportTicketActivityEntity a=new SupportTicketActivityEntity();a.setTicket(t);a.setActorUserId(p.user().getId());a.setActorType("admin");
            a.setEventType("response");a.setMessage(r.response().trim());t.getActivities().add(a);
        }
        tickets.save(t);
        return ApiResponse.ok(Ticket.from(t));
    }
}
