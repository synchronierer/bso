package de.igsnanstein.bso;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LiveModeStaticUiTest {
    @Test void allSensitivePagesRequireServerHealthBeforeHidingDemoNotice() throws Exception {
        for(String page:new String[]{"index.html","login.html","import.html","roster.html"}){
            String html=resource("static/"+page);
            assertTrue(html.contains("src=\"/live-mode.js\""),page+" missing runtime mode script");
            assertTrue(html.contains("data-demo-only"),page+" missing fail-closed warning");
            assertTrue(html.contains("data-live-only"),page+" missing live-only guidance");
        }
        String script=resource("static/live-mode.js");
        assertTrue(script.contains("state.live!==true"));
        assertTrue(script.contains("node.hidden=true"));
    }
    @Test void liveModeDefaultsOff() throws Exception {
        String props=resource("application.properties");
        assertTrue(props.contains("bso.live-mode=${BSO_LIVE_MODE:false}"));
    }
    private String resource(String path) throws Exception {
        try(var stream=getClass().getClassLoader().getResourceAsStream(path)){
            assertNotNull(stream,"Missing resource: "+path);
            return new String(stream.readAllBytes(),StandardCharsets.UTF_8);
        }
    }
}
