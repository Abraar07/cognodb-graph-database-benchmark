import os
import pandas as pd
import matplotlib.pyplot as plt

CSV_FILE = "benchmark_results.csv"
RESULTS_DIR = "results"
os.makedirs(RESULTS_DIR, exist_ok=True)

df = pd.read_csv(CSV_FILE)
order = ["CognoDB", "Apache AGE", "Memgraph", "FalkorDB", "ArcadeDB"]
df["Database"] = pd.Categorical(df["Database"], categories=order, ordered=True)
df = df.sort_values("Database")

def chart(filename, title, cols, labels, ylabel="Latency (ms)"):
    vals = df[cols].apply(pd.to_numeric, errors="coerce")
    fig, ax = plt.subplots(figsize=(10, 5.5))
    x = range(len(df))
    w = 0.8 / len(cols)
    for i, col in enumerate(cols):
        pos = [p + (i-(len(cols)-1)/2)*w for p in x]
        ax.bar(pos, vals[col], width=w, label=labels[i])
    ax.set_xticks(list(x))
    ax.set_xticklabels(df["Database"])
    ax.set_ylabel(ylabel)
    ax.set_title(title)
    ax.grid(axis="y", alpha=0.25)
    ax.legend()
    fig.tight_layout()
    fig.savefig(os.path.join(RESULTS_DIR, filename), dpi=200)
    plt.close(fig)

def single(filename, title, col, ylabel):
    vals = pd.to_numeric(df[col], errors="coerce")
    fig, ax = plt.subplots(figsize=(10, 5.5))
    ax.bar(df["Database"], vals)
    ax.set_ylabel(ylabel)
    ax.set_title(title)
    ax.grid(axis="y", alpha=0.25)
    fig.tight_layout()
    fig.savefig(os.path.join(RESULTS_DIR, filename), dpi=200)
    plt.close(fig)

chart("1-hop-latency.png", "1-Hop Traversal Latency",
      ["1-Hop P50 (ms)", "1-Hop P95 (ms)"], ["P50", "P95"])
chart("2-hop-latency.png", "2-Hop Traversal Latency",
      ["2-Hop P50 (ms)", "2-Hop P95 (ms)"], ["P50", "P95"])
chart("3-hop-latency.png", "3-Hop Traversal Latency",
      ["3-Hop P50 (ms)", "3-Hop P95 (ms)"], ["P50", "P95"])
chart("point-lookup.png", "Point Lookup Latency",
      ["Point P50 (ms)", "Point P95 (ms)"], ["P50", "P95"])
chart("indexed-lookup.png", "Indexed / Filtered Lookup Latency",
      ["Indexed P50 (ms)", "Indexed P95 (ms)"], ["P50", "P95"])
chart("aggregation.png", "Aggregation Latency",
      ["Aggregation P50 (ms)", "Aggregation P95 (ms)"], ["P50", "P95"])
single("mixed-throughput.png", "Mixed Read/Write Throughput",
       "Mixed Throughput (ops/sec)", "Throughput (ops/sec)")
chart("footprint.png", "Observable Database Footprint",
      ["Storage (MB)", "Memory (MB)"], ["Storage", "Memory"], "Size (MB)")

print("Generated charts in results/")
