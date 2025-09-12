package listingservice.listingservice.lock;

import lombok.RequiredArgsConstructor;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class ListingLock {

    private final RedissonClient redisson;

    @FunctionalInterface
    public interface LockedJob {
        void run() throws Exception;
    }

    /**
     * 对指定 listingId 加互斥锁。
     * @param listingId 业务主键
     * @param job       拿到锁后要执行的逻辑
     * @return true=执行成功(拿到了锁并执行完)；false=没拿到锁
     */
    public boolean withListingLock(Long listingId, LockedJob job) {
        String key = "lock:listing:" + listingId;
        RLock lock = redisson.getLock(key);
        try {
            // 最多等 3s，拿到后持有 10s（看业务时长可调）
            if (lock.tryLock(3, 10, TimeUnit.SECONDS)) {
                try {
                    job.run();
                    return true;
                } finally {
                    // 正常释放
                    lock.unlock();
                }
            } else {
                // 等待超时，没拿到锁
                return false;
            }
        } catch (Exception e) {
            // 这里可加日志；出错认为失败
            return false;
        }
    }
}