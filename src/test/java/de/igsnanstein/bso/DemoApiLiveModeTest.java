package de.igsnanstein.bso;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DemoApiLiveModeTest {
    @Test void defaultsToDemoWithoutExplicitActivation() {
        var api=new DemoApi(mock(JdbcTemplate.class));
        assertEquals(Boolean.FALSE,api.health().get("live"));
        assertEquals("DEMO – NICHT PRODUKTIV",api.health().get("mode"));
    }

    @Test void reportsLiveOnlyWhenOperatorFlagIsTrue() {
        var api=new DemoApi(mock(JdbcTemplate.class));
        ReflectionTestUtils.setField(api,"liveMode",true);
        assertEquals(Boolean.TRUE,api.health().get("live"));
        assertEquals("PRODUKTIV",api.health().get("mode"));
    }
}
