# DurableFlow Engine – Native Durable Execution Engine
---
## 🎯 Project Overview

The DurableFlow Engine is developed as part of the Software Engineer Intern assignment.
The objective of this project is to design a lightweight workflow execution engine that guarantees durable step execution, even in the presence of crashes or parallel execution.

**This system ensures:**

1. Deterministic step sequencing

2. Exactly-once execution semantics

3. Safe parallel processing

4. Reliable crash recovery

The project reflects real-world distributed workflow principles implemented using native Java constructs.
---

## 🛠️ Technologies Used

☕ Java 24 – Core implementation

🗄️ SQLite – Persistent storage layer

⚡ Virtual Threads – Parallel step execution

🔢 AtomicLong – Deterministic sequence tracking

🧵 HikariCP – Database connection pooling

📦 Maven Shade Plugin – Fat JAR packaging
---

### 🧾 Core Engine Features
Deterministic Sequence Tracking

Each workflow instance maintains - AtomicLong sequence

Every step execution generates a unique key -> {id}-{sequence}


**Example:**
```bash
create-record-1
provision-laptop-2
provision-access-3
```

This guarantees:

💠Stable execution order

💠Deterministic replay

💠Unique identification of each step

---

## 🔄 Loop Handling

For workflows containing loops:
```java
    for (int i = 0; i < 3; i++) {
        context.step("process-item", ...);
    }
```

Generated step keys:
```bash
    process-item-1
    process-item-2
    process-item-3
```

If a crash occurs mid-loop:

Completed steps → marked SUCCESS

Current step → may remain IN_PROGRESS

On restart:

SUCCESS steps are skipped

IN_PROGRESS steps are safely re-executed

This ensures correct loop resumption without duplicate side effects.

⚡ Thread Safety During Parallel Execution

Parallel steps are executed using:

```java
    Executors.newVirtualThreadPerTaskExecutor()
```

### Thread safety is ensured through:


🔢 AtomicLong counter – thread-safe sequence generation

💾 Transactional execution – commit on success, rollback on failure

📚 SQLite WAL mode – improved concurrent read/write behavior

🔁 Retry mechanism – handles database is locked errors

🔐 Primary key enforcement – prevents duplicate step entries

🛡 Crash Recovery Mechanism


The engine stores step states in SQLite:

SUCCESS → step already completed

IN_PROGRESS → partial execution (zombie step)

On application restart:

SUCCESS steps are skipped

IN_PROGRESS steps are re-executed safely

This guarantees exactly-once execution semantics.

---

## ▶ How to Run the Project
🟢 Step 1: Build the Project

Open a terminal in the project root directory and run:

```bash
    ./mvnw clean package
```

🟢 Step 2: Run the Application

``` bash
    java -jar target/durableflow-engine-1.0.0.jar
```

🔴 Step 3: Simulate Crash

```bash
    java -jar target/durableflow-engine-1.0.0.jar crash
```

Restart normally to observe resume behavior.

---

## ⭐ Bonus Implementations

💠Automatic step ID generation

💠SQLite WAL mode optimization

💠Retry strategy for DB lock handling

💠Zombie step detection

💠Graceful connection pool shutdown

💠Fat runnable JAR packaging

---

## 🏁 Conclusion

The DurableFlow Engine demonstrates a practical and reliable implementation of durable workflow execution. By combining deterministic sequence tracking, transactional persistence, and safe parallel execution, the system ensures crash-resilient and thread-safe workflow processing aligned with real-world distributed system principles.