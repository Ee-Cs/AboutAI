# Redis
## Redis GUI Client Screenshots
- [Find Employees by Occupation](./images/Screenshot_Find_Employees_by_Occupation.jpg)
- [Find Employees near City](./images/Screenshot_Find_Employees_near_City.jpg)
- [Aggregate Employees by Gender](./images/Screenshot_Aggregate_Employees_by_Gender.jpg )

## Redis Services Architecture
| Service | Redis API | Data Structure | Purpose |
|---|---|---|---|
| `EmployeeDirectVectorService` | `vsim` | Vector Sets + JSON | Lightweight, decoupled |
| `EmployeeIndexedSearchService` | `ftSearch` (KNN) | Hashes + FT Index | Schema-managed, rich metadata |

KNN vector search finds the top k nearest neighbors to a query vector.

---

## Documentation
### Redis Acronyms
| Acronym | Description |
|---------|---------------------|
| **BF**  | Bloom Filter        |
| **CF**  | Cuckoo Filter       |
| **CMS** | Count-Min Sketch    |
| **FT**  | Full-Text Search    |
| **KNN** | K-Nearest Neighbors |
| **TS**  | Time Series         |

### Develop with Redis
- https://redis.io/docs/latest/develop/
- https://redis.io/docs/latest/develop/clients/jedis/queryjson/
- https://redis.io/docs/latest/develop/clients/jedis/vecsearch/
- https://redis.io/docs/latest/develop/clients/jedis/transpipe/
- https://redis.io/docs/latest/develop/clients/jedis/prob/

### Deep Java Library classes for model loading and inference.
It is the library that defines a Java-based deep learning framework. \
DJL is an open source Java framework for deep learning created by AWS.

Criteria load Model: https://github.com/deepjavalibrary/djl/blob/master/docs/load_model.md

### Deep learning frameworks like TensorFlow and PyTorch
- https://huggingface.co/sentence-transformers/all-MiniLM-L6-v2
- https://djl.ai/extensions/tokenizers/

---