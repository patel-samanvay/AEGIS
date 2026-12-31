package com.aegis.mobileforensics

import android.os.SystemClock
import java.time.Instant
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object DeviceRun {
    private val gate=Mutex()
    suspend fun collect(scanner:Scanner,mode:String,repo:Repository,scheduled:Boolean=false,
        progress:(String,Int,Int)->Unit={_,_,_->}):Pair<Scan,List<Sample>> = gate.withLock {
        val start=SystemClock.elapsedRealtime()
        val feed=repo.feed()
        val prefs=repo.prefs()
        require(prefs.consent)
        val index=IndicatorIndex(feed,Instant.now())
        val packages=scanner.visible()
        require(packages.isNotEmpty())
        val next=AtomicInteger()
        val completed=AtomicInteger()
        val observations=arrayOfNulls<Sample>(packages.size)
        coroutineScope {
            repeat(if(scheduled) 1 else 2) {
                launch(Dispatchers.IO) {
                    while(true) {
                        ensureActive()
                        val i=next.getAndIncrement()
                        if(i>=packages.size) break
                        val pkg=packages[i]
                        val sample=try { scanner.installed(pkg,mode=="Full") { ensureActive() } }
                        catch(e:Exception) {
                            ensureActive()
                            Sample(pkg,errors=listOf("Package metadata unavailable"))
                        }
                        observations[i]=assess(sample,feed,prefs.weights,index=index)
                        progress(pkg,completed.incrementAndGet(),packages.size)
                    }
                }
            }
        }
        val apps=observations.requireNoNulls().toList()
        val scan=Scan(mode,apps.size,SystemClock.elapsedRealtime()-start,feed.version,weights=prefs.weights,
            feedDigest=digest(json.toJson(feed).toByteArray()),automatic=scheduled)
        val ctx=currentCoroutineContext()
        repo.saveScan(scan,apps,scheduled) {ctx.ensureActive()}
        scan to apps
    }
}
