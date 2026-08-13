# Graph Database Benchmark

This project benchmarks **CognoDB Cloud against four other graph database platforms** using the same dataset, equivalent logical workloads, and a common benchmark client. The goal is to evaluate how CognoDB compares with established graph database systems across traversal latency, lookup performance, aggregation, concurrent read/write throughput, and observable resource footprint.

The benchmark uses a processed sample of the public **SNAP soc-Pokec** social-network dataset. All five platforms were loaded with the same **237,653 user nodes and 150,000 FRIEND relationships**. Query workloads use the same logical operations and the same set of start-node IDs across the platforms.

---

# 1. Project Overview

## 1.1 Objective

The primary objective is to benchmark **CognoDB Cloud** against four comparable graph database systems:

- Apache AGE
- Memgraph
- FalkorDB
- ArcadeDB

The benchmark compares the five systems using the same dataset and equivalent logical workloads.

The evaluated metrics are:

1. 1-hop traversal latency
2. 2-hop traversal latency
3. 3-hop traversal latency
4. Point lookup latency
5. Indexed/filtered lookup latency
6. Aggregation latency
7. Concurrent mixed read/write throughput
8. Observable resource footprint

Data-loading throughput is also measured and documented separately because it is a required ingest metric.

## 1.2 Why These Four Comparison Databases?

The four comparison systems were selected to provide credible reference points across different graph-database architectures and deployment models:

- **Apache AGE** — a PostgreSQL extension that adds graph capabilities to a relational database. It provides a useful reference for graph workloads implemented inside PostgreSQL.
- **Memgraph** — a native graph database designed for graph workloads and supports Cypher-based querying, making it a direct comparison for traversal and lookup workloads.
- **FalkorDB** — a graph database built on Redis, providing a different storage/runtime architecture while supporting graph query workloads.
- **ArcadeDB** — a multi-model database with graph capabilities and an OpenCypher-compatible query interface, providing another graph-oriented comparison point.

Together, these systems provide a range of comparable graph database implementations rather than comparing CognoDB only against one type of database.

The comparison is therefore:

**CognoDB Cloud vs. Apache AGE vs. Memgraph vs. FalkorDB vs. ArcadeDB**

## 1.3 Common Dataset and Workloads

Every platform was loaded with the same processed dataset:

- **237,653 User nodes**
- **150,000 FRIEND relationships**

The benchmark uses the same logical query operations across all platforms:

- 1-hop traversal
- 2-hop traversal
- 3-hop traversal
- Point lookup by `user_id`
- Indexed lookup by `user_id`
- Aggregation
- Mixed 80% read / 20% write workload

The same ten start-node IDs were used for the traversal and lookup workloads:

```text
78849
11226
78414
818073
475717
919781
1065815
569862
371311
405395
```

---

# 2. Dataset

## 2.1 Dataset Source

The benchmark is based on the **soc-Pokec online social network dataset** from the **Stanford Network Analysis Project (SNAP)**.

SNAP describes soc-Pokec as a directed online social network dataset. The original public dataset is substantially larger than the benchmark sample used here.

Official source:

https://snap.stanford.edu/data/soc-Pokec.html

SNAP dataset collection:

https://snap.stanford.edu/data/

The original SNAP collection reports soc-Pokec at approximately **1.63 million nodes and 30.62 million edges**. This benchmark uses a smaller processed sample to keep the workload practical across all five platforms.

## 2.2 Dataset Size Used in This Benchmark

The exact dataset loaded into every platform contains:

| Entity | Count |
|---|---:|
| User nodes | 237,653 |
| FRIEND relationships | 150,000 |

The relationship count satisfies the assessment requirement of using a public dataset with at least 100,000 relationships.

## 2.3 Dataset Preparation

The original SNAP data was processed into benchmark-friendly CSV files.

The repository contains:

```text
data/
└── benchmark/
    ├── pokec-150k-users.csv
    └── pokec-150k-relationships.csv
```

The processed dataset contains:

### Users

Each user is represented as a `User` node and includes the properties required by the benchmark, including:

- `user_id`
- user profile attributes used by the benchmark
- `age`
- `gender`

### Relationships

Each relationship represents a friendship connection:

```text
(:User)-[:FRIEND]->(:User)
```

The same node and relationship entries were loaded into every database.

---

# 3. Database Setup

The local comparison databases were deployed using Docker. CognoDB was evaluated as a cloud-hosted database.

## 3.1 Apache AGE

Apache AGE was deployed using PostgreSQL with the AGE extension.

Setup process:

1. Start the PostgreSQL/AGE Docker container.
2. Create the benchmark database.
3. Enable the AGE extension.
4. Create the graph used by the benchmark.
5. Load the processed user and relationship data.
6. Execute the benchmark through the PostgreSQL/AGE client.

Apache AGE was selected as a PostgreSQL-based graph reference system.

## 3.2 CognoDB Cloud

CognoDB was evaluated using its cloud-hosted Bolt endpoint.

Setup process:

1. Create/use the CognoDB Cloud database instance.
2. Obtain the Bolt connection endpoint and credentials.
3. Connect through the Neo4j-compatible Java driver.
4. Load the benchmark dataset.
5. Create the required `user_id` index.
6. Execute the benchmark workloads.

Credentials are supplied through environment variables and are not stored in the repository.

## 3.3 Memgraph

Memgraph was deployed locally using Docker.

Setup process:

1. Start the Memgraph Docker container.
2. Connect through Bolt on the configured local port.
3. Create/load the benchmark graph.
4. Load the 237,653 users and 150,000 relationships.
5. Create the `user_id` index.
6. Execute the benchmark workloads using the Neo4j Java driver.

## 3.4 FalkorDB

FalkorDB was deployed locally using Docker/Redis.

Setup process:

1. Start the FalkorDB container.
2. Connect through the Redis/FalkorDB endpoint.
3. Create the `pokec` graph.
4. Load the same users and relationships.
5. Create the `user_id` index.
6. Execute graph queries and mixed workloads through the Java client.

## 3.5 ArcadeDB

ArcadeDB was deployed locally using Docker.

Setup process:

1. Start the ArcadeDB Docker container.
2. Create the `pokec` database.
3. Connect through the ArcadeDB HTTP API.
4. Load the same users and relationships.
5. Configure the `user_id` lookup/index where supported.
6. Execute the benchmark workloads through the Java HTTP client.

## 3.6 Resource Configuration

The benchmark requirement calls for equivalent CPU, RAM, and storage limits across the comparison systems.

The final submission should document the actual resource limits used:

| Database | Deployment |                       vCPU |                        RAM |             Storage | 
|---|---|---------------------------:|---------------------------:|--------------------:|
| Apache AGE | Docker |                        0.5 |                     512 MB | 79.33 MB | 
| CognoDB Cloud | Cloud | 0.5 | 512 MB |              509 MB | 
| Memgraph | Docker |        0.5 |        512 MB |              465 MB | 
| FalkorDB | Docker |        0.5 |        512 MB |            13.16 MB | 
| ArcadeDB | Docker |        0.5 |        512 MB | 85.80 MB | 



---

# 4. Data Loading

## 4.1 Loading Methods

| Database | Loading method |
|---|---|
| Apache AGE | Java/PostgreSQL client loading into AGE graph structures |
| CognoDB | Java Neo4j-compatible driver with batched graph operations |
| Memgraph | Java Neo4j driver with batched graph operations |
| FalkorDB | Java Redis/FalkorDB client with graph operations |
| ArcadeDB | Java HTTP API with graph commands |

The same processed CSV dataset was used for all five platforms.

## 4.2 Ingest Throughput Results

Loading measurements were obtained during the hands-on data-loading phase.

### Apache AGE

- Users loaded: **237,653**
- User loading time: **483.017 s**
- User loading throughput: **492.02 users/s**
- Relationships loaded: **150,000**
- Relationship loading time: **2,064.307 s**
- Relationship loading throughput: **72.66 relationships/s**
- Total loading time: **2,547.324 s**

### CognoDB

- Users loaded: **237,653**
- User loading time: **315.938 s**
- User loading throughput: **752.21 users/s**
- Relationships loaded: **150,000**
- Relationship loading time: **231.392 s**
- Relationship loading throughput: **648.26 relationships/s**
- Total loading time: **547.329 s**

### Memgraph

- Users loaded: **237,653**
- User loading time: **9.403 s**
- User loading throughput: **25,274.17 users/s**
- Relationships loaded: **150,000**
- Relationship loading time: **4.985 s**
- Relationship loading throughput: **30,090.27 relationships/s**
- Total loading time: **14.388 s**

### FalkorDB

- Users loaded: **237,653**
- User loading time: **23.188 s**
- User loading throughput: **10,248.96 users/s**
- Relationships loaded: **150,000**
- Relationship loading time: **22.779 s**
- Relationship loading throughput: **6,585.01 relationships/s**
- Total loading time: **45.968 s**

### ArcadeDB

- Users loaded: **237,653**
- User loading time: **46.425 s**
- User loading throughput: **5,119.07 users/s**
- Relationships loaded: **150,000**
- Relationship loading time: **257.675 s**
- Relationship loading throughput: **582.13 relationships/s**
- Total loading time: **304.100 s**

### Loading Comparison

| Database | Users | Relationships | User Throughput (nodes/s) | Relationship Throughput (relationships/s) | Total Load Time (s) |
|---|---:|---:|---:|---:|---:|
| Apache AGE | 237,653 | 150,000 | 492.02 | 72.66 | 2,547.324 |
| CognoDB | 237,653 | 150,000 | 752.21 | 648.26 | 547.329 |
| Memgraph | 237,653 | 150,000 | 25,274.17 | 30,090.27 | 14.388 |
| FalkorDB | 237,653 | 150,000 | 10,248.96 | 6,585.01 | 45.968 |
| ArcadeDB | 237,653 | 150,000 | 5,119.07 | 582.13 | 304.100 |

> The total loading time is the sum of the measured user-loading and relationship-loading phases. It is reported separately from the per-phase throughput measurements.

---

# 5. Benchmark Methodology

## 5.1 Hardware and Environment

The benchmark was executed from the same client machine for all database tests.

The local databases were run through Docker. CognoDB was accessed as a cloud-hosted database.

Record the actual client and resource configuration below before final submission:

| Configuration | Value              |
|---|--------------------|
| Operating system | windows            |
| RAM | 512 MB             |
| Storage | 1 GiB              |
| Java version | 25.0.2 |
| Docker version | 29.7.2 |

## 5.2 Query Workloads

The same logical workloads were implemented for every database.

### 1-Hop Traversal

Starting from a selected user:

```text
User → FRIEND → User
```

### 2-Hop Traversal

```text
User → FRIEND → FRIEND → User
```

### 3-Hop Traversal

```text
User → FRIEND → FRIEND → FRIEND → User
```

### Point Lookup

Find a user using the `user_id` property.

### Indexed / Filtered Lookup

Find a user using the `user_id` property with the platform's available index/filter mechanism.

The benchmark records which index was configured on each platform.

### Aggregation

A count/aggregation workload is executed over the `User` graph data.

### Mixed Read/Write Workload

The mixed workload uses:

- **20 concurrent clients**
- **80% reads**
- **20% writes**

Throughput is reported in operations per second.

## 5.3 Iterations and Warm-up

Each read workload was measured over **100 iterations** after the benchmark warm-up phase.

For each workload the benchmark records:

- P50 latency
- P95 latency
- Average latency
- Successful executions
- Failed executions

Latency values are reported in milliseconds.

## 5.4 Mixed Workload Configuration

The same workload configuration was used across the platforms:

```text
Concurrency: 20 clients
Read operations: 80%
Write operations: 20%
```

The benchmark records:

- total operations
- successful operations
- failed operations
- sustained throughput in operations/sec

## 5.5 Measurement Method

Latency is measured around the database operation using wall-clock timing.

For each read workload, 100 measured latency values are collected after
warm-up and sorted from lowest to highest.

- **P50 (50th percentile):** the middle latency value. Approximately 50%
  of requests complete at or below this latency.
- **P95 (95th percentile):** the latency value below which approximately
  95% of requests complete. It shows the higher-latency behavior and
  helps identify occasional slow requests.
- **Average:** arithmetic mean of all successful latency measurements.

For example, if 100 requests are measured:

- P50 is around the **50th sorted value**.
- P95 is around the **95th sorted value**.

Failed executions are recorded separately and are not silently converted
into successful latency measurements.

For footprint:

- storage size is reported when the database exposes a usable measurement;
- memory usage is reported when the database exposes a usable measurement;
- otherwise the result is reported as **N/A / Not Observable**.
---

# 6. Benchmark Results

All results below come from the final benchmark run.

## 6.1 1-Hop Traversal

| Database | P50 (ms) | P95 (ms) | Average (ms) | Success | Failed |
|---|---:|---:|---:|---:|---:|
| Apache AGE | 197.715 | 397.546 | 220.042 | 100 | 0 |
| CognoDB | 621.889 | 631.780 | 623.128 | 100 | 0 |
| Memgraph | 2.152 | 11.796 | 4.710 | 100 | 0 |
| FalkorDB | 0.724 | 1.860 | 0.885 | 100 | 0 |
| ArcadeDB | 2.565 | 8.018 | 4.031 | 100 | 0 |

<img src="results/1-hop-latency.png" width="600">

---

## 6.2 2-Hop Traversal

| Database | P50 (ms) | P95 (ms) | Average (ms) | Success | Failed |
|---|---:|---:|---:|---:|---:|
| Apache AGE | 198.160 | 396.960 | 215.868 | 100 | 0 |
| CognoDB | 622.790 | 641.869 | 625.369 | 100 | 0 |
| Memgraph | 2.189 | 3.336 | 4.128 | 100 | 0 |
| FalkorDB | 0.594 | 0.700 | 0.602 | 100 | 0 |
| ArcadeDB | 2.001 | 3.087 | 2.682 | 100 | 0 |

<img src="results/2-hop-latency.png" width="600">

---

## 6.3 3-Hop Traversal

| Database | P50 (ms) | P95 (ms) | Average (ms) | Success | Failed |
|---|---:|---:|---:|---:|---:|
| Apache AGE | 199.115 | 396.316 | 218.932 | 100 | 0 |
| CognoDB | 614.843 | 645.776 | 619.728 | 100 | 0 |
| Memgraph | 1.892 | 8.328 | 4.332 | 100 | 0 |
| FalkorDB | 0.903 | 1.174 | 0.916 | 100 | 0 |
| ArcadeDB | 1.716 | 2.510 | 1.967 | 100 | 0 |

<img src="results/3-hop-latency.png" width="600">

---

## 6.4 Point Lookup

| Database | P50 (ms) | P95 (ms) | Average (ms) | Success | Failed |
|---|---:|---:|---:|---:|---:|
| Apache AGE | 196.910 | 390.486 | 202.982 | 100 | 0 |
| CognoDB | 621.536 | 629.850 | 622.754 | 100 | 0 |
| Memgraph | 1.887 | 6.814 | 3.959 | 100 | 0 |
| FalkorDB | 0.826 | 2.381 | 1.120 | 100 | 0 |
| ArcadeDB | 1.771 | 2.813 | 2.029 | 100 | 0 |

<img src="results/point-lookup.png" width="600">

---

## 6.5 Indexed / Filtered Lookup

| Database | Index / Filter Property | P50 (ms) | P95 (ms) | Average (ms) | Success | Failed |
|---|---|---:|---:|---:|---:|---:|
| Apache AGE | `user_id` lookup | 0.718 | 0.902 | 0.738 | 100 | 0 |
| CognoDB | `user_id` | 622.501 | 631.503 | 623.873 | 100 | 0 |
| Memgraph | `user_id` | 1.571 | 6.383 | 3.296 | 100 | 0 |
| FalkorDB | `user_id` | 0.496 | 0.608 | 0.507 | 100 | 0 |
| ArcadeDB | `user_id` lookup | 2.170 | 3.930 | 2.668 | 100 | 0 |

<img src="results/indexed-lookup.png" width="600">

---

## 6.6 Aggregation

| Database | P50 (ms) | P95 (ms) | Average (ms) | Success | Failed |
|---|---:|---:|---:|---:|---:|
| Apache AGE | **FAILED** | **FAILED** | **FAILED** | 0 | 100 |
| CognoDB | 1,394.838 | 1,471.836 | 1,404.108 | 100 | 0 |
| Memgraph | 105.906 | 177.382 | 119.874 | 100 | 0 |
| FalkorDB | 84.259 | 106.513 | 76.208 | 100 | 0 |
| ArcadeDB | 209.690 | 304.545 | 229.996 | 100 | 0 |

<img src="results/indexed-lookup.png" width="600">


> Apache AGE aggregation is reported as **FAILED** because all 100 executions failed. It is not assigned a latency value.

---

## 6.7 Mixed Read/Write Workload

Configuration:

```text
20 concurrent clients
80% reads
20% writes
```

| Database | Concurrency | Read | Write | Total Operations | Successful | Failed | Throughput (ops/sec) |
|---|---:|---:|---:|---:|---:|---:|---:|
| Apache AGE | 20 | 80% | 20% | 63 | 63 | 0 | 4.63 |
| CognoDB | 20 | 80% | 20% | 344 | 344 | 0 | 32.47 |
| Memgraph | 20 | 80% | 20% | 1,672 | 1,672 | 0 | 142.66 |
| FalkorDB | 20 | 80% | 20% | 11,542 | 11,542 | 0 | **1,147.11** |
| ArcadeDB | 20 | 80% | 20% | 5,452 | 4,691 | 761 | 541.34 |

<img src="results/mixed-throughput.png" width="600">

---

## 6.8 Footprint

| Database |  Storage | Memory |
|---|---------:|---:|
| Apache AGE | 79.33 MB | N/A |
| CognoDB |   509 MB | N/A |
| Memgraph |   464 MB | N/A |
| FalkorDB | 13.16 MB | 59.00 MB |
| ArcadeDB | 85.80 MB | N/A |

Only values exposed by the database/platform were reported.

<img src="results/footprint.png" width="600"> 
where a meaningful comparison is possible.

---

# 7. Final Comparison

The following table provides the compact comparison of the eight benchmark metrics.

Latency values are **P50/P95 in milliseconds**. Mixed workload is **operations/sec**.

| Database | 1-Hop | 2-Hop | 3-Hop | Point Lookup | Indexed Lookup | Aggregation | Mixed Throughput | Footprint |
|---|---:|---:|---:|---:|---:|---:|---:|---|
| **Apache AGE** | 197.71 / 397.55 | 198.16 / 396.96 | 199.11 / 396.32 | 196.91 / 390.49 | 0.72 / 0.90 | FAILED | 4.63 | 79.33 MB / N/A |
| **CognoDB** | 621.89 / 631.78 | 622.79 / 641.87 | 614.84 / 645.78 | 621.54 / 629.85 | 622.50 / 631.50 | 1394.84 / 1471.84 | 32.47 | N/A / N/A |
| **Memgraph** | 2.15 / 11.80 | 2.19 / 3.34 | 1.89 / 8.33 | 1.89 / 6.81 | 1.57 / 6.38 | 105.91 / 177.38 | 142.66 | N/A / N/A |
| **FalkorDB** | **0.72 / 1.86** | **0.59 / 0.70** | **0.90 / 1.17** | **0.83 / 2.38** | **0.50 / 0.61** | **84.26 / 106.51** | **1,147.11** | N/A / 59.00 MB |
| **ArcadeDB** | 2.56 / 8.02 | 2.00 / 3.09 | 1.72 / 2.51 | 1.77 / 2.81 | 2.17 / 3.93 | 209.69 / 304.55 | 541.34 | 85.80 MB / N/A |

---

# 8. Analysis

## 8.1 Traversal Performance

FalkorDB produced the lowest P50 latency across the three traversal workloads in this benchmark:

- 1-hop: **0.724 ms**
- 2-hop: **0.594 ms**
- 3-hop: **0.903 ms**

Memgraph and ArcadeDB also produced low-millisecond traversal latency.

Apache AGE showed substantially higher traversal latency in this setup, while CognoDB showed the highest traversal P50 values among the successfully measured platforms.

## 8.2 Lookup Performance

FalkorDB achieved the lowest indexed lookup P50 at **0.496 ms**.

Apache AGE also produced a very low indexed lookup latency of **0.718 ms**, although its regular point lookup was much slower.

Memgraph and ArcadeDB remained in the low-millisecond range.

CognoDB's lookup workloads were approximately 620 ms P50 in this test environment.

## 8.3 Aggregation Performance

FalkorDB produced the lowest successful aggregation P50:

**84.259 ms**

Memgraph followed at:

**105.906 ms**

ArcadeDB measured:

**209.690 ms**

CognoDB measured:

**1,394.838 ms**

Apache AGE's aggregation workload failed for all 100 measured executions and is therefore reported as **FAILED**.

## 8.4 Mixed Workload Throughput

FalkorDB achieved the highest mixed-workload throughput:

**1,147.11 ops/sec**

ArcadeDB achieved:

**541.34 ops/sec**

Memgraph achieved:

**142.66 ops/sec**

CognoDB achieved:

**32.47 ops/sec**

Apache AGE achieved:

**4.63 ops/sec**

ArcadeDB had 761 failed operations during its mixed workload, so its throughput should be considered together with its failure count rather than interpreted in isolation.

## 8.5 Data Loading

Memgraph had the shortest total loading time at **14.388 seconds**, followed by FalkorDB at **45.968 seconds**.

CognoDB required **547.329 seconds**, while ArcadeDB required **304.100 seconds**.

Apache AGE required **2,547.324 seconds** for the measured user and relationship loading phases.

The loading results show that ingest performance varies substantially across the database implementations and loading APIs.

---

# 9. Caveats and Failed Workloads

The benchmark results should be interpreted with the following caveats.

## Apache AGE aggregation

The aggregation workload failed in all 100 executions:

```text
Success: 0
Failed: 100
```

The result is reported as **FAILED** rather than assigning an artificial latency value.

## ArcadeDB mixed workload

ArcadeDB completed:

```text
Total operations: 5452
Successful: 4691
Failed: 761
```

The measured throughput was **541.34 ops/sec**.

The failure count is retained in the results.

## Footprint observability

Not every platform exposed directly comparable storage and memory measurements through the benchmark interface.

Reported values:

- Apache AGE storage: 79.33 MB
- FalkorDB graph memory: 59.00 MB
- ArcadeDB storage: 85.80 MB

Other footprint fields are reported as **N/A / Not Observable** rather than estimated.

## CognoDB Cloud deployment

CognoDB was evaluated as a cloud-hosted database, whereas the other comparison systems were locally deployed through Docker. Network and managed-service effects may therefore influence CognoDB's latency and throughput.

The CognoDB endpoint was accessed through its cloud Bolt connection.

## Query-language differences

The benchmark uses equivalent logical workloads across platforms, but the underlying query languages/APIs and execution engines are not identical. The comparison therefore represents practical benchmark performance for equivalent graph operations rather than a claim that every database executed byte-for-byte identical query plans.

## Index creation differences

The benchmark attempted to create/configure a `user_id` index on the platforms where supported. Some platforms reported that the index already existed or that the platform-specific index syntax was not accepted. The benchmark still records the resulting lookup performance and documents these caveats.

---

# 10. Reproducibility

## 10.1 Requirements

Install:

- Java
- Maven
- Docker
- Git

For CognoDB, create/configure the required cloud database credentials.

## 10.2 Clone the Repository

```bash
git clone https://github.com/Abraar07/cognodb-graph-database-benchmark.git
cd cognodb-benchmark
```

## 10.3 Prepare the Dataset

Place the processed benchmark files under:

```text
data/benchmark/
├── pokec-150k-users.csv
└── pokec-150k-relationships.csv
```

The dataset must contain:

```text
237,653 users
150,000 relationships
```

## 10.4 Start Local Databases

Start the Docker containers for:

```text
Apache AGE
Memgraph
FalkorDB
ArcadeDB
```

Configure each database using the setup instructions in Section 3.


## 10.5 Build the Project

```bash
mvn clean package
```

## 10.6 Run the Benchmark

Run:

```text
benchmark.BenchmarkRunner
```

The runner executes the benchmark against:

```text
Apache AGE
CognoDB
Memgraph
FalkorDB
ArcadeDB
```

## 10.7 Generated Results

After execution, the benchmark generates:

```text
benchmark_results.csv
benchmark_results.txt
```

The CSV contains machine-readable benchmark measurements.

The TXT file contains the human-readable benchmark report and final comparison.

---

# 11. Repository Structure

```text
graph-database-benchmark/
│
├── README.md
├── pom.xml
├── benchmark_results.csv       # Machine-readable benchmark results
├── benchmark_results.txt       # Human-readable benchmark results
│
├── data/
│   └── benchmark/
│       ├── pokec-150k-users.csv
│       └── pokec-150k-relationships.csv
│
├── results/
│   ├── 1-hop-latency.png
│   ├── 2-hop-latency.png
│   ├── 3-hop-latency.png
│   ├── point-lookup.png
│   ├── indexed-lookup.png
│   ├── aggregation.png
│   ├── mixed-throughput.png
│   └── footprint.png
│
└── src/
    └── main/
        └── java/
            ├── ApacheDB/
            ├── CongoDB/
            ├── MemographDB/
            ├── FolkorDB/
            ├── ArcadeDB/
            └── benchmark/
```

---

# 12. Conclusion

This benchmark evaluates CognoDB Cloud against four graph database alternatives using a common dataset and equivalent graph workloads.

In the measured environment, FalkorDB produced the strongest overall latency and mixed-workload throughput results, while Memgraph and ArcadeDB also demonstrated low-latency graph query performance. CognoDB completed all measured query workloads successfully but showed higher latency and lower mixed-workload throughput in this test configuration. Apache AGE demonstrated very low indexed lookup latency but higher traversal latency and a failed aggregation workload.

These results are specific to the tested dataset, resource configuration, client environment, deployment model, and benchmark implementation. 
