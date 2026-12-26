package com.tomato.tomato_backend.controller;
import com.tomato.tomato_backend.model.*;
import com.tomato.tomato_backend.repository.*;
import com.tomato.tomato_backend.service.DispatchService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import java.util.*;
import java.util.concurrent.*;
@RestController
public class TrackController {
    private final OrderRepository orders; private final AppUserRepository users;
    private final ExecutorService pool=Executors.newCachedThreadPool();
    public TrackController(OrderRepository o,AppUserRepository u){orders=o;users=u;}

    @GetMapping(value="/api/orders/{id}/track",produces=MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter track(@PathVariable String id){
        SseEmitter emitter=new SseEmitter(120000L);
        pool.execute(()->{
            try{
                for(int i=0;i<60;i++){
                    OrderEntity o=orders.findById(id).orElseThrow(()->new RuntimeException("NOT_FOUND"));
                    Double rlat=null,rlng=null; double eta=15;
                    if(o.getRiderId()!=null){
                        var r=users.findById(o.getRiderId());
                        if(r.isPresent()){ rlat=r.get().getLat(); rlng=r.get().getLng();
                            double km=DispatchService.dist(rlat,rlng,o.getDropLat(),o.getDropLng());
                            eta=Math.max(1,km/25.0*60); // 25 km/h speed
                        }
                    }
                    Map<String,Object> data=new LinkedHashMap<>();
                    data.put("order_id",id); data.put("status",o.getStatus().name());
                    data.put("rider_id",o.getRiderId()); data.put("rider_lat",rlat); data.put("rider_lng",rlng);
                    data.put("eta_minutes",Math.round(eta)); data.put("eta",Math.round(eta));
                    emitter.send(SseEmitter.event().name("tracking").data(data));
                    if(o.getStatus()==OrderStatus.DELIVERED) break;
                    Thread.sleep(2000);
                }
                emitter.complete();
            }catch(Exception e){ emitter.completeWithError(e); }
        });
        return emitter;
    }
}