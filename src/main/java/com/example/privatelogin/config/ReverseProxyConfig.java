
package com.example.privatelogin.config;

import org.apache.catalina.valves.RemoteIpValve;
import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.ForwardedHeaderFilter;

//@Configuration
public class ReverseProxyConfig {

    @Bean
    public TomcatServletWebServerFactory tomcatFactory() {
        TomcatServletWebServerFactory factory = new TomcatServletWebServerFactory();
        factory.addContextValves(remoteIpValve());
        return factory;
    }

    @Bean
    public RemoteIpValve remoteIpValve() {

        String p10 = "10\\.\\d+\\.\\d+\\.\\d+";
        String p192 = "192\\.168\\.\\d+\\.\\d+";
        String p172 = "172\\.(1[6-9]|2[0-9]|3[0-1])\\.\\d+\\.\\d+";

        RemoteIpValve valve = new RemoteIpValve();
        valve.setRemoteIpHeader("x-forwarded-for");
        valve.setProxiesHeader("x-forwarded-by");
        valve.setProtocolHeader("x-forwarded-proto");
        valve.setTrustedProxies(String.join("|", p10, p192, p172));
        return valve;
    }

    @Bean
    public ForwardedHeaderFilter forwardedHeaderFilter() {
        return new ForwardedHeaderFilter();
    }
}
