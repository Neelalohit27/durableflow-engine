package com.lohit.app;

import com.lohit.engine.DatabaseManager;
import com.lohit.engine.DurableContext;
import com.lohit.examples.EmployeeOnboardingWorkflow;

public class App {

    public static void main(String[] args) throws Exception {

        boolean simulateCrash = false;

        if (args.length > 0 && args[0].equalsIgnoreCase("crash")) {
            simulateCrash = true;
        }

        try {
            DurableContext context = new DurableContext("workflow-1");
            EmployeeOnboardingWorkflow workflow =
                    new EmployeeOnboardingWorkflow(context);

            workflow.run(simulateCrash);

        } finally {
            DatabaseManager.shutdown();  // ✅ prevents lingering Hikari thread
        }
    }
}
