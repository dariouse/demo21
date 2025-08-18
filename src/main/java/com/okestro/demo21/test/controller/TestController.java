package com.okestro.demo21.test.controller;

import com.okestro.demo21.test.service.TestService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.locks.ReentrantLock;

@Slf4j
@RestController
@RequiredArgsConstructor
public class TestController {

    private final TestService testService;
    // --- 요청 카운트 관리 ---
    private final ReentrantLock lock = new ReentrantLock();
    private int totalRequests = 0;

    private int incAndGetInFlight() {
        lock.lock();
        try {
            totalRequests++;
            return totalRequests;
        } finally {
            lock.unlock();
        }
    }

    @GetMapping("/test")
    public String test() {

        int now = incAndGetInFlight();

        log.info("Request {} {}", Thread.currentThread(), now);
        var result = testService.Instance();

        return "OK";
    }

    @GetMapping("/test2")
    public String test2() throws Exception {

        log.info("Request {}", Thread.currentThread());

        // 3개의 Virtual Thread 실행
        List<Callable<String>> tasks = List.of(
                () -> testService.Instance(),
                () -> testService.Instance(),
                () -> testService.Instance()
        );

        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

        List<Future<String>> futures = executor.invokeAll(tasks);

        for (Future<String> f : futures) {
            String result = f.get(); // 결과 대기 (또는 무시 가능)
            log.info("Result: {}", result);
        }

        executor.shutdown(); // 리소스 정리

        log.info("Response {}", Thread.currentThread());
        return "OK";
    }
}
