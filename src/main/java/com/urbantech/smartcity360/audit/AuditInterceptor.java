package com.urbantech.smartcity360.audit;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.urbantech.smartcity360.audit.AuditLabels.Described;
import com.urbantech.smartcity360.audit.service.AuditService;

/**
 * Records every change made through the API after it has finished, whether it worked or not.
 * One place covers every module, so no service has to remember to log. A failure to write the log
 * is reported but never breaks the user's request.
 */
@Component
public class AuditInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(AuditInterceptor.class);

    private final AuditService audit;

    public AuditInterceptor(AuditService audit) {
        this.audit = audit;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        try {
            Described described = AuditLabels.describe(request.getMethod(), request.getRequestURI());
            if (described == null) {
                return;
            }
            String actor = request.getRemoteUser() != null ? request.getRemoteUser() : "unknown";
            audit.record(actor, described.action(), described.target(), response.getStatus());
        } catch (RuntimeException e) {
            log.warn("Could not write the audit log entry", e);
        }
    }
}
