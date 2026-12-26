package com.tomato.tomato_backend.controller;
import com.tomato.tomato_backend.model.*;
import com.tomato.tomato_backend.repository.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/riders")
public class RiderController {
    private final AppUserRepository users; private final OfferRepository offers; private final OrderRepository orders;
    public RiderController(AppUserRepository u,OfferRepository f,OrderRepository o){users=u;offers=f;orders=o;}

    @PostMapping("/{id}/location")
    public Map<String,Object> location(@PathVariable String id,@RequestBody Map<String,Object> body){
        AppUser r=users.findById(id).orElseThrow(()->new RuntimeException("NOT_FOUND"));
        if(body.get("lat") instanceof Number n) r.setLat(n.doubleValue());
        if(body.get("lng") instanceof Number n) r.setLng(n.doubleValue());
        r.setLastPingAt(System.currentTimeMillis()); r.setOnline(true); users.save(r);
        return Map.of("id",id,"lat",r.getLat(),"lng",r.getLng(),"online",true);
    }

    @GetMapping("/{id}/offers")
    public Map<String,Object> offers(@PathVariable String id){
        List<Object> list=new ArrayList<>(); long now=System.currentTimeMillis();
        for(Offer f: offers.findByRiderIdAndStatus(id,"PENDING")){
            if(f.getExpiresAt()>now) list.add(Map.of("offer_id",f.getId(),"order_id",f.getOrderId(),"expires_at",f.getExpiresAt()));
        }
        return Map.of("offers",list);
    }

    @PostMapping("/{id}/offers/{offerId}/accept")
    @Transactional
    public synchronized Map<String,Object> accept(@PathVariable String id,@PathVariable String offerId){
        Offer f=offers.findById(offerId).orElseThrow(()->new RuntimeException("NOT_FOUND"));
        if(!f.getRiderId().equals(id)) throw new RuntimeException("FORBIDDEN");
        if(!"PENDING".equals(f.getStatus()) || f.getExpiresAt()<System.currentTimeMillis()){
            f.setStatus("EXPIRED"); offers.save(f); throw new RuntimeException("OFFER_EXPIRED");
        }
        OrderEntity o=orders.findById(f.getOrderId()).orElseThrow(()->new RuntimeException("NOT_FOUND"));
        if(o.getRiderId()!=null) throw new RuntimeException("ALREADY_ASSIGNED");
        AppUser r=users.findById(id).orElseThrow(()->new RuntimeException("NOT_FOUND"));
        long active=orders.countByRiderIdAndStatusIn(id,List.of(OrderStatus.READY,OrderStatus.PICKED_UP));
        if(active>=(r.getCapacity()==null?2:r.getCapacity())) throw new RuntimeException("CAPACITY_FULL");
        o.setRiderId(id); o.setAssignedAt(System.currentTimeMillis()); orders.save(o);
        f.setStatus("ACCEPTED"); offers.save(f);
        return OrderController.view(o);
    }
}