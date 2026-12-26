package com.tomato.tomato_backend.controller;
import com.fasterxml.jackson.databind.*;
import com.tomato.tomato_backend.model.*;
import com.tomato.tomato_backend.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.*;
@RestController @RequestMapping("/api/payments")
public class PaymentController {
    private final OrderRepository orders; private final PaymentEventRepository events;
    @Value("${app.webhook-secret}") private String secret;
    public PaymentController(OrderRepository o,PaymentEventRepository e){orders=o;events=e;}

    @PostMapping("/webhook")
    public Map<String,Object> webhook(@RequestHeader("X-Signature") String sig,@RequestBody String raw) throws Exception {
        // sig format: t=123,v1=abc
        String t=null,v1=null;
        for(String p:sig.split(",")){ if(p.startsWith("t="))t=p.substring(2); if(p.startsWith("v1="))v1=p.substring(3); }
        if(t==null||v1==null) throw new RuntimeException("FORBIDDEN_SIGNATURE");
        long ts=Long.parseLong(t);
        if(Math.abs(System.currentTimeMillis()/1000-ts)>300) throw new RuntimeException("FORBIDDEN_OLD_WEBHOOK");
        Mac mac=Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));
        byte[] hash=mac.doFinal((t+"."+raw).getBytes(StandardCharsets.UTF_8));
        StringBuilder hex=new StringBuilder(); for(byte b:hash) hex.append(String.format("%02x",b));
        if(!hex.toString().equals(v1)) throw new RuntimeException("FORBIDDEN_SIGNATURE");

        JsonNode node=new ObjectMapper().readTree(raw);
        String eventId=node.path("id").asText();
        String orderId=node.path("data").path("order_id").asText();
        if(events.existsById(eventId)) throw new RuntimeException("DUPLICATE_EVENT");
        events.save(new PaymentEvent(eventId,orderId,System.currentTimeMillis()));
        if("payment.succeeded".equals(node.path("type").asText())){
            orders.findById(orderId).ifPresent(o->{o.setPaid(true);orders.save(o);});
        }
        return Map.of("ok",true);
    }
}