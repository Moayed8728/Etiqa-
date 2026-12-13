package com.etiqa.emoney.modules.authentication.service;

import com.etiqa.emoney.exception.WorkflowException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class DemoCodeDelivery {
    private static final Logger LOG = LoggerFactory.getLogger(DemoCodeDelivery.class);
    private final boolean enabled;

    public DemoCodeDelivery(@Value("${app.demo.enabled}") boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void send(String registeredEmail, String code) {
        if (!enabled) {
            throw new WorkflowException("Verification delivery is unavailable in this installation.");
        }
        LOG.info("[LOCAL DEMO MAILBOX] To {} | verification code {} | expires in five minutes", registeredEmail, code);
    }
}
