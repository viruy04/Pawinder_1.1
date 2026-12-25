package com.example.pawinder_11;
import android.os.Bundle;
import android.os.Debug;
import android.os.Process;
import android.os.SystemClock;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.pawinder_11.api.ApiClient;
import com.example.pawinder_11.api.PawinderApi;
import com.example.pawinder_11.logic.feed.FeedLogicProvider;
import com.example.pawinder_11.model.Pet;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import retrofit2.Response;

@RunWith(AndroidJUnit4.class)
public class Pz06PerfTest {
    private static final String URL = "http://127.0.0.1:18066/";
    private PawinderApi api;
    private static void line(String s) {
        Bundle b = new Bundle();
        b.putString("stream", "\nPZ06 " + s + "\n");
        InstrumentationRegistry.getInstrumentation().sendStatus(0, b);
    }
    private String request(int page) {
        long start=SystemClock.elapsedRealtimeNanos();
        int code=0; boolean valid=false; String err="-"; int actual=-1;
        try {
            Response<List<Pet>> r=api.getPets(page,1).execute();
            code=r.code(); List<Pet> pets=r.body();
            if(pets!=null&&!pets.isEmpty()) actual=pets.get(0).getId();
            valid=FeedLogicProvider.getInstance().isUsableResponse(r.isSuccessful(),pets)
                && pets.size()==1 && actual==page+1 && ("Pet-"+(page+1)).equals(pets.get(0).getName());
        } catch(Exception e) {err=e.getClass().getSimpleName();}
        double ms=(SystemClock.elapsedRealtimeNanos()-start)/1e6;
        return String.format(Locale.US,"REQUEST,%d,%d,%d,%b,%.3f,%s",page,code,actual,valid,ms,err);
    }
    private boolean series(String mode,int rep,int workers,int count) throws Exception {
        ExecutorService pool=Executors.newFixedThreadPool(workers);
        AtomicLong peak=new AtomicLong(Debug.getPss());
        AtomicBoolean running=new AtomicBoolean(true);
        AtomicInteger samples=new AtomicInteger(1);
        Thread sampler=new Thread(()->{
            while(running.get()){
                peak.accumulateAndGet(Debug.getPss(),Math::max); samples.incrementAndGet();
                SystemClock.sleep(25);
            }
        });
        sampler.start();
        long cpu=Process.getElapsedCpuTime(), start=SystemClock.elapsedRealtimeNanos();
        List<Future<String>> futures=new ArrayList<>();
        for(int p=0;p<count;p++){final int page=p; futures.add(pool.submit(()->request(page)));}
        List<String> rows=new ArrayList<>();
        try { for(Future<String> f:futures) rows.add(f.get(100,TimeUnit.SECONDS)); }
        finally {pool.shutdownNow();running.set(false);sampler.join(2000);}
        long cpuMs=Process.getElapsedCpuTime()-cpu;
        double duration=(SystemClock.elapsedRealtimeNanos()-start)/1e6;
        peak.accumulateAndGet(Debug.getPss(),Math::max);samples.incrementAndGet();
        int good=0; List<Double> ms=new ArrayList<>();
        for(String row:rows){String[] a=row.split(",");if(Boolean.parseBoolean(a[4]))good++;ms.add(Double.parseDouble(a[5]));line(mode+","+rep+","+workers+","+row);}
        Collections.sort(ms); double p95=ms.get((int)Math.ceil(.95*count)-1);
        line(String.format(Locale.US,"SERIES,%s,%d,%d,%d,%d,%.3f,%.3f,%.3f,%d,%d,%d,%.3f",mode,rep,workers,count,good,ms.get(0),p95,ms.get(ms.size()-1),peak.get(),samples.get(),cpuMs,duration));
        return good==count && p95<=2000 && peak.get()<=262144;
    }
    @Test public void measure() throws Exception {
        String actual=ApiClient.getApi().getPets(0,1).request().url().toString();
        if(!actual.startsWith(URL)) throw new AssertionError("Wrong endpoint; abort without network");
        api=ApiClient.getApi();
        line("START,"+InstrumentationRegistry.getArguments().getString("revision","unknown")+",endpoint="+actual);
        if(!series("warmup",0,1,5)) throw new AssertionError("Warmup failed");
        for(int i=1;i<=3;i++) series("baseline",i,1,20);
        for(int i=1;i<=3;i++) series("load",i,2,20);
        for(int n:new int[]{4,8}) if(!series("stress",1,n,20)) break;
        series("recovery",1,1,20);
    }
}
