package cl.duoc.barriodigital.mqadmin.adapter.in.web;

import cl.duoc.barriodigital.mqadmin.adapter.out.messaging.AuditEventFactory;
import cl.duoc.barriodigital.mqadmin.adapter.out.messaging.AuditPublisher;
import cl.duoc.barriodigital.mqadmin.application.usecase.QueueHttpService;
import cl.duoc.barriodigital.mqadmin.application.usecase.RabbitAdminService;
import cl.duoc.barriodigital.mqadmin.application.usecase.RabbitManagementClient;
import cl.duoc.barriodigital.mqadmin.infrastructure.config.MqProtectionProperties;
import cl.duoc.barriodigital.mqadmin.infrastructure.security.ServiceIdentityFilter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Con la identidad exigida, una llamada directa con headers de identidad falsos no llega ni al control de rol. */
@WebMvcTest(controllers = QueueController.class, properties = "barriodigital.edge.identity-required=true")
@Import({QueueHttpService.class, MqExceptionHandler.class, ServiceIdentityFilter.class, AdminGateFilter.class})
class ServiceIdentityMvcTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private RabbitAdminService admin;

    @MockitoBean
    private RabbitManagementClient management;

    @MockitoBean
    private MqProtectionProperties protection;

    @MockitoBean
    private AuditEventFactory auditEvents;

    @MockitoBean
    private AuditPublisher auditPublisher;

    @Test
    void headersDeIdentidadSinTokenResponden401() throws Exception {
        mvc.perform(get("/api/mq/queues")
                        .header("X-User-Id", "intruso")
                        .header(AdminCaller.HEADER_USER_ROLES, "Admin"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value(ServiceIdentityFilter.UNAUTHORIZED_MESSAGE))
                .andExpect(jsonPath("$.path").value("/api/mq/queues"));
        verify(management, never()).listQueues();
    }

    @Test
    void tokenBasuraResponde401() throws Exception {
        mvc.perform(get("/api/mq/queues").header("Authorization", "Bearer abc.def.ghi")
                        .header(AdminCaller.HEADER_USER_ROLES, "Admin"))
                .andExpect(status().isUnauthorized());
        verify(management, never()).listQueues();
    }
}