package com.tomato.tomato_backend.controller;
import com.tomato.tomato_backend.model.*;
import com.tomato.tomato_backend.repository.*;
import com.tomato.tomato_backend.service.JwtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/eval")
public class EvalController {
    private final AppUserRepository users; private final JwtUtil jwt;
      private final OrderRepository orders;
    private final OfferRepository offers;
    @Value("${app.eval-enabled:true}") private boolean enabled;
      public EvalController(AppUserRepository u, JwtUtil j, OrderRepository o, OfferRepository f){users=u;jwt=j;orders=o;offers=f;}

    @PostMapping("/actors")
    public Map<String,Object> actors(@RequestBody Map<String,Object> body){
        if(!enabled) throw new RuntimeException("FORBIDDEN");
        int riders=((Number)body.getOrDefault("riders",0)).intValue();
        int rests=((Number)body.getOrDefault("restaurants",0)).intValue();
        int custs=((Number)body.getOrDefault("customers",0)).intValue();
        int cap=body.get("rider_capacity")==null?2:((Number)body.get("rider_capacity")).intValue();
        Map near=(Map)body.getOrDefault("near",Map.of("lat",28.61,"lng",77.20));
        double lat=((Number)near.getOrDefault("lat",28.61)).doubleValue();
        double lng=((Number)near.getOrDefault("lng",77.20)).doubleValue();

        List<Object> rList=new ArrayList<>(), restList=new ArrayList<>(), cList=new ArrayList<>();
        for(int i=0;i<riders;i++){
            AppUser u=new AppUser(UUID.randomUUID().toString(),"rider"+i,Role.RIDER,cap,
                    lat+(Math.random()-0.5)*0.02, lng+(Math.random()-0.5)*0.02, System.currentTimeMillis(), true);
            users.save(u);
            rList.add(Map.of("id",u.getId(),"token",jwt.create(u.getId(),"RIDER"),"capacity",cap));
        }
        for(int i=0;i<rests;i++){
            AppUser u=new AppUser(UUID.randomUUID().toString(),"rest"+i,Role.RESTAURANT,0,lat,lng,System.currentTimeMillis(),true);
            users.save(u);
            restList.add(Map.of("id",u.getId(),"token",jwt.create(u.getId(),"RESTAURANT")));
        }
        for(int i=0;i<custs;i++){
            AppUser u=new AppUser(UUID.randomUUID().toString(),"cust"+i,Role.CUSTOMER,0,lat+0.01,lng+0.01,System.currentTimeMillis(),true);
            users.save(u);
            cList.add(Map.of("id",u.getId(),"token",jwt.create(u.getId(),"CUSTOMER")));
        }
        return Map.of("riders",rList,"restaurants",restList,"customers",cList);
    }

    @PostMapping("/pay")
    public Map<String,Object> pay(@RequestBody Map<String,Object> body){
        if(!enabled) throw new RuntimeException("FORBIDDEN");
        String orderId = String.valueOf(body.get("order_id"));
        OrderEntity o = orders.findById(orderId)
            .orElseThrow(() -> new RuntimeException("NOT_FOUND"));
        o.setPaid(true);
        orders.save(o);
        return OrderController.view(o);
    }
        @GetMapping("/debug")
    public Map<String,Object> debug(){
        long now=System.currentTimeMillis();
        List<Object> riders=new ArrayList<>();
        for(AppUser r: users.findByRoleAndOnlineTrue(Role.RIDER)){
            riders.add(Map.of("id",r.getId().substring(0,8),"ping_age_sec",(now-(r.getLastPingAt()==null?0:r.getLastPingAt()))/1000,"lat",String.valueOf(r.getLat()),"lng",String.valueOf(r.getLng())));
        }
        List<Object> ready=new ArrayList<>();
        for(OrderEntity o: orders.findByStatus(OrderStatus.READY)){
            List<Object> offs=new ArrayList<>();
            for(String st: List.of("PENDING","EXPIRED","ACCEPTED")){
                for(Offer f: offers.findByOrderIdAndStatus(o.getId(),st)){
                    offs.add(Map.of("rider",f.getRiderId().substring(0,8),"status",st,"expires_in_sec",(f.getExpiresAt()-now)/1000));
                }
            }
            ready.add(Map.of("order",o.getId().substring(0,8),"rider_id",String.valueOf(o.getRiderId()),"pickup",o.getPickupLat()+","+o.getPickupLng(),"offers",offs));
        }
        return Map.of("online_riders",riders,"ready_orders",ready);
    }
}
