package com.tomato.tomato_backend.controller;
import com.tomato.tomato_backend.model.*;
import com.tomato.tomato_backend.repository.*;
import com.tomato.tomato_backend.service.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/orders")
public class OrderController {
    private final OrderRepository orders; private final AppUserRepository users;
    private final JwtUtil jwt; private final DispatchService dispatch;
    public OrderController(OrderRepository o,AppUserRepository u,JwtUtil j,DispatchService d){orders=o;users=u;jwt=j;dispatch=d;}

    static Double num(Map b,String... keys){ for(String k:keys){ if(b.get(k) instanceof Number n) return n.doubleValue(); } return null; }
    static String str(Map b,String... keys){ for(String k:keys){ if(b.get(k)!=null) return b.get(k).toString(); } return null; }
    public static Map<String,Object> view(OrderEntity o){
        Map<String,Object> m=new LinkedHashMap<>();
        m.put("id",o.getId()); m.put("status",o.getStatus().name()); m.put("total",o.getTotal());
        m.put("customer_id",o.getCustomerId()); m.put("restaurant_id",o.getRestaurantId());
        m.put("rider_id",o.getRiderId()); m.put("paid",o.isPaid());
        return m;
    }

    @PostMapping
    public Map<String,Object> create(@RequestHeader(value="Authorization",required=false) String auth,
                                     @RequestHeader(value="Idempotency-Key",required=false) String key,
                                     @RequestBody Map<String,Object> body){
        String cust=jwt.userId(auth);
        if(cust==null) throw new RuntimeException("FORBIDDEN");
        if(key!=null){ var old=orders.findByIdempotencyKey(key); if(old.isPresent()) return view(old.get()); }
        String restId=str(body,"restaurant_id","restaurantId","restaurant");
        Double total=num(body,"total","amount","price"); if(total==null) total=100.0;
        Double plat=num(body,"pickup_lat","pickupLat"), plng=num(body,"pickup_lng","pickupLng");
        Double dlat=num(body,"drop_lat","dropLat","lat"), dlng=num(body,"drop_lng","dropLng","lng");
        if(restId!=null){ var r=users.findById(restId); if(r.isPresent()){ if(plat==null)plat=r.get().getLat(); if(plng==null)plng=r.get().getLng(); } }
        if(plat==null)plat=28.61; if(plng==null)plng=77.20; if(dlat==null)dlat=plat+0.01; if(dlng==null)dlng=plng+0.01;
        OrderEntity o=new OrderEntity(UUID.randomUUID().toString(),cust,restId,null,OrderStatus.PLACED,total,false,key,plat,plng,dlat,dlng,System.currentTimeMillis(),null,null,null);
        orders.save(o); return view(o);
    }

    @GetMapping("/{id}")
    public Map<String,Object> get(@PathVariable String id){
        return view(orders.findById(id).orElseThrow(()->new RuntimeException("NOT_FOUND")));
    }

    @PostMapping("/{id}/status")
    public Map<String,Object> status(@PathVariable String id,@RequestBody Map<String,Object> body){
        OrderEntity o=orders.findById(id).orElseThrow(()->new RuntimeException("NOT_FOUND"));
        String s=str(body,"status","to","new_status"); if(s==null) throw new RuntimeException("INVALID_STATUS");
        OrderStatus next=OrderStatus.valueOf(s.toUpperCase());
        boolean ok=switch(o.getStatus()){
            case PLACED -> next==OrderStatus.ACCEPTED||next==OrderStatus.CANCELLED;
            case ACCEPTED -> next==OrderStatus.READY||next==OrderStatus.CANCELLED;
            case READY -> next==OrderStatus.PICKED_UP||next==OrderStatus.CANCELLED;
            case PICKED_UP -> next==OrderStatus.DELIVERED;
            default -> false;
        };
        if(!ok) throw new RuntimeException("ILLEGAL_TRANSITION");
        if(next==OrderStatus.ACCEPTED && !o.isPaid()) throw new RuntimeException("PAYMENT_PENDING");
        if(next==OrderStatus.PICKED_UP && o.getRiderId()==null) throw new RuntimeException("NO_RIDER_ASSIGNED");
        o.setStatus(next);
        if(next==OrderStatus.READY) o.setReadyAt(System.currentTimeMillis());
        orders.save(o);
        if(next==OrderStatus.READY) dispatch.enqueue(o.getId()); // queue me gaya, HTTP me dispatch nahi
        return view(o);
    }
}