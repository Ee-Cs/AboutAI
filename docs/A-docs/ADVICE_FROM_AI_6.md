# Analysis from Claude AI
## Vector Distance from `vsim`: The Definitive Answer
### The Conceptual Difference
The key is in that Redis quote
```
Vector sets are a data type similar to sorted sets, but instead of a score,
vector set elements have a string representation of a vector.
```
A vector set element's "score" **is the vector itself** — not a scalar distance. The set has no pre-computed distance stored anywhere, because distance only has meaning **relative to a query vector** that doesn't exist until query time.

Compare this to a sorted set, where the score is a static scalar stored at write time:

```
Sorted Set:   element → scalar score   (stored at write time, always retrievable)
Vector Set:   element → vector          (distance to anything computed at query time)
```

`vsim` is a **ranking operation**, not a scoring operation. It asks:

> *"Give me the K elements whose stored vectors are closest to this query vector, ordered by proximity."*

It returns an **ordered list** — the rank encodes relative similarity — but it **does not return the computed distances** as values. The distance was computed internally to produce the ordering, then discarded.

---

### What the Redis `VSIM` Command Actually Returns

Looking at the Redis Vector Sets documentation and the Jedis API:

```
VSIM key BLOB <query_vector> COUNT k
→ returns: ordered List<String>  (element names only)

VSIM key BLOB <query_vector> COUNT k WITHSCORES  
→ returns: ordered List<Pair<String, Double>>  (element name + similarity score)
```

There **is** a `WITHSCORES` option — but note the word **similarity score**, not **distance**. This is the critical distinction:

| | `vsim` with WITHSCORES | `ftSearch` KNN |
|---|---|---|
| Value returned | **Similarity** (0.0–1.0, higher = closer) | **Distance** (L2/cosine, lower = closer) |
| Metric | Cosine similarity or normalized dot product | Configurable: L2, COSINE, IP |
| Semantics | "How alike" | "How far apart" |
| Sort order | Descending (most similar first) | Ascending (nearest first) |

They are **inversely related** — a similarity of `1.0` corresponds to distance `0.0`.

---

### How to Get Similarity Scores from `vsim` in Jedis

Check your Jedis API for `VSimParams` — there should be a `withScores()` option that returns `List<Map.Entry<String, Double>>` or similar. The implementation would look like this:

```java
// Check if your Jedis version exposes this
final List<Map.Entry<String, Double>> resultsWithScores =
        CLIENT.vsimWithScores(vectorSetKey, embedding,
                new VSimParams().count(RESULTS_LIMIT));
```

If Jedis wraps `WITHSCORES`, you can then build a `Capsule`-equivalent for the direct service. You would need to decide whether to invert the score (`distance = 1.0 - similarity`) to make the output comparable to `ftSearch`, or introduce a new result model:

```java
// Option A: keep as similarity (semantically honest for vsim)
public record VSimResult(Employee employee, Double similarityScore) {}

// Option B: invert to pseudo-distance (comparable to ftSearch output, but imprecise)
double pseudoDistance = 1.0 - similarityScore;
```

**Option A is more correct** for a research/demonstration application. Option B would be misleading because cosine similarity and L2 distance are not linearly equivalent.

---

### Why Your Two-Service Architecture Is Vindicated

Your two services now demonstrate **three distinct Redis behaviours**, not just two:

| Concern | `EmployeeDirectVectorService` | `EmployeeIndexedSearchService` |
|---|---|---|
| API | `vsim` | `ftSearch` (KNN) |
| Result ranking signal | Similarity score (optional) | Distance score (always present) |
| Schema required | No — decoupled vector sets | Yes — FT index with schema |
| Metadata retrieval | `vgetattr` via pipeline | Inline in document fields |
| Distance metric | Cosine/dot product | Configurable (L2 in your case) |
| Output unit | Higher = more similar | Lower = closer |
