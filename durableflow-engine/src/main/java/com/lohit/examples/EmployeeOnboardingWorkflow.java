package com.lohit.examples;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.lohit.engine.DurableContext;

public class EmployeeOnboardingWorkflow {

    private final DurableContext context;

    public EmployeeOnboardingWorkflow(DurableContext context) {
        this.context = context;
    }

    public void run(boolean simulateCrashAfterStep1) throws Exception {

        // STEP 1 - Sequential
        String employeeId = context.step(
                "create-record",
                () -> {
                    System.out.println("Creating employee record...");
                    Thread.sleep(1000);
                    return "EMP-123";
                },
                String.class
        );

        if (simulateCrashAfterStep1) {
            System.out.println("Simulating crash after Step 1...");
            System.exit(1);
        }

        // STEP 2 & 3 - Parallel (Virtual Threads)
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {

            Future<String> laptopFuture = executor.submit(() ->
                    context.step(
                            "provision-laptop",
                            () -> {
                                System.out.println("Provisioning laptop...");
                                Thread.sleep(1500);
                                return "Laptop-Assigned";
                            },
                            String.class
                    )
            );

            Future<String> accessFuture = executor.submit(() ->
                    context.step(
                            "provision-access",
                            () -> {
                                System.out.println("Provisioning access...");
                                Thread.sleep(1200);
                                return "Access-Granted";
                            },
                            String.class
                    )
            );

            // Wait for both parallel tasks
            laptopFuture.get();
            accessFuture.get();
        }

        // STEP 4 - Sequential
        context.step(
                "send-welcome-email",
                () -> {
                    System.out.println("Sending welcome email...");
                    Thread.sleep(800);
                    return "Email-Sent";
                },
                String.class
        );

        System.out.println("Workflow completed successfully!");
    }
}
