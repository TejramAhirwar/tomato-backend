package com.tomato.tomato_backend.service;
import com.tomato.tomato_backend.model.*;
import com.tomato.tomato_backend.repository.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.util.concurrent.*;
@Service
public class DispatchService {
    private final OrderRepository orders; private final AppUserRepository users; private final OfferRepository offers;
    private final Queue<String> queue=new ConcurrentLinkedQueue<>();
    public DispatchService(OrderRepository o,AppUserRepository u,OfferRepository f){orders=o;users=u;offers=f;}
    public void enqueue(String orderId){ queue.add(orderId); }

    @Scheduled(fixedDelay=2000)
    @Transactional
    public void worker(){
        // expire old offers, phir dobara queue me daalo
        long now=System.currentTimeMillis();
        for(OrderEntity o: orders.findByStatus(OrderStatus.READY)){
            if(o.getRiderId()==null && !queue.contains(o.getId())) queue.add(o.getId());
        }
        String id;
        while((id=queue.poll())!=null){
            Optional<OrderEntity> opt=orders.findById(id);
            if(opt.isEmpty()) continue;
            OrderEntity o=opt.get();
            if(o.getStatus()!=OrderStatus.READY || o.getRiderId()!=null) continue;
            // pending offer hai to wait karo
            List<Offer> pending=offers.findByOrderIdAndStatus(id,"PENDING");
            boolean active=false;
            for(Offer f:pending){ if(f.getExpiresAt()>now) active=true; else {f.setStatus("EXPIRED"); offers.save(f);} }
            if(active) continue;
            // jin riders ko pehle offer gaya, unko dobara mat do
            Set<String> tried=new HashSet<>();
            for(Offer f:offers.findByOrderIdAndStatus(id,"EXPIRED")) tried.add(f.getRiderId());
            // nearest rider dhundo
            AppUser best=null; double bestDist=1e18;
            for(AppUser r: users.findByRoleAndOnlineTrue(Role.RIDER)){
                if(tried.contains(r.getId())) continue;
                if(r.getLastPingAt()!=null && now-r.getLastPingAt()>60000){ r.setOnline(false); users.save(r); continue; }
                long activeOrders=orders.countByRiderIdAndStatusIn(r.getId(),List.of(OrderStatus.READY,OrderStatus.PICKED_UP));
                int cap=r.getCapacity()==null?2:r.getCapacity();
                if(activeOrders>=cap) continue;
                double d=dist(o.getPickupLat(),o.getPickupLng(),r.getLat(),r.getLng());
                if(d<bestDist){bestDist=d;best=r;}
            }
            if(best!=null && bestDist<10){ // 10 km radius
                Offer f=new Offer(UUID.randomUUID().toString(),id,best.getId(),"PENDING",now+30000,now);
                offers.save(f);
            }
        }
    }
    public static double dist(Double lat1,Double lng1,Double lat2,Double lng2){
        if(lat1==null||lng1==null||lat2==null||lng2==null) return 0;
        double R=6371, dLat=Math.toRadians(lat2-lat1), dLng=Math.toRadians(lng2-lng1);
        double a=Math.sin(dLat/2)*Math.sin(dLat/2)+Math.cos(Math.toRadians(lat1))*Math.cos(Math.toRadians(lat2))*Math.sin(dLng/2)*Math.sin(dLng/2);
        return R*2*Math.atan2(Math.sqrt(a),Math.sqrt(1-a));
    }
}