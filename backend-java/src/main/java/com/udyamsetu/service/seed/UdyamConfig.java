package com.udyamsetu.service.seed;

import com.udyamsetu.config.UdyamProperties;
import org.springframework.stereotype.Component;

@Component
public class UdyamConfig {
    private final UdyamProperties properties;
    public UdyamConfig(UdyamProperties properties){this.properties=properties;}
    public boolean seedOnStartup(){return properties.isSeedOnStartup();}
    public boolean demoUserSeedOnStartup(){return properties.isDemoUserSeedOnStartup();}
}
