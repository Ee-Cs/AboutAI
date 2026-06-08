# Redis

- https://redis.io/docs/latest/develop/
- https://redis.io/docs/latest/develop/clients/jedis/queryjson/
- https://redis.io/docs/latest/develop/clients/jedis/vecsearch/
- https://redis.io/docs/latest/develop/clients/jedis/transpipe/
- https://redis.io/docs/latest/develop/clients/jedis/prob/

---
### Deep Java Library classes for model loading and inference.
It is the library that defines a Java-based deep learning framework. \
DJL is an open source Java framework for deep learning created by AWS.

Criteria load Model: https://github.com/deepjavalibrary/djl/blob/master/docs/load_model.md

---
### Deep learning frameworks like TensorFlow and PyTorch
- https://huggingface.co/sentence-transformers/all-MiniLM-L6-v2
- https://djl.ai/extensions/tokenizers/

---

Some not important comments from AI to generated logic: 
As a Deep Java Library (DJL) developer building corporate systems for banking, insurance, and telecoms, I can confidently tell you: **yes, this occupation approximation is absolutely possible and is exactly what vector search and text embeddings are designed to solve!** In enterprise environments (such as HR mapping, client profiling, or compliance tracking), using rigid keyword matchings like `String.contains("lawyer")` is highly brittle because it fails to capture synonyms like *"attorney"*, *"solicitor"*, or *"barrister"*.
By passing the occupation string to the HuggingFace `all-MiniLM-L6-v2` model through DJL, the text is converted into a $384$-dimensional dense vector embedding. This embedding mathematically captures the semantic meaning of the words. When you query Redis using `vsim` with a generic term like `"lawyer"`, Redis computes the distance (e.g., $L_2$ distance or Cosine similarity) between your query vector and the stored occupation vectors. Occupations sharing semantic closeness will have smaller vector distances and will naturally rank highest in the results.
