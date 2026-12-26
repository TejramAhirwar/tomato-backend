package com.tomato.tomato_backend.controller;
import com.tomato.tomato_backend.model.*;
import com.tomato.tomato_backend.repository.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/support")
public class SupportController {
    private final OrderRepository orders;
    public SupportController(OrderRepository o){orders=o;}

    @PostMapping("/ask")
    public Map<String,Object> ask(@RequestBody Map<String,Object> body){
        String orderId=body.getOrDefault("order_id",body.getOrDefault("orderId","")).toString();
        String q=body.getOrDefault("question",body.getOrDefault("message","")).toString().toLowerCase();
        // tool call: real order data lao
        OrderEntity o=orders.findById(orderId).orElseThrow(()->new RuntimeException("NOT_FOUND"));
        long mins=(System.currentTimeMillis()-o.getCreatedAt())/60000;
        String reason="NONE";
        if(o.getStatus()==OrderStatus.PLACED && !o.isPaid()) reason="PAYMENT_PENDING";
        else if(o.getStatus()==OrderStatus.ACCEPTED && mins>15) reason="RESTAURANT_DELAY";
        else if(o.getStatus()==OrderStatus.READY && o.getRiderId()==null) reason="NO_RIDER";
        else if(o.getStatus()==OrderStatus.PICKED_UP && mins>40) reason="RIDER_DELAY";
        else if(mins>30) reason="RESTAURANT_DELAY";

        String answer;
        if(q.contains("late")||q.contains("why")){
            answer="Your order is "+o.getStatus()+". Delay reason: "+reason+". It has been "+mins+" minutes since order placed.";
        }else{
            answer="Your order status is "+o.getStatus()+". Rider assigned: "+(o.getRiderId()!=null)+". Paid: "+o.isPaid()+".";
        }
        return Map.of("answer",answer,"order_id",o.getId(),"status",o.getStatus().name(),
                "delay_reason",reason,"classification",reason);
    }
}