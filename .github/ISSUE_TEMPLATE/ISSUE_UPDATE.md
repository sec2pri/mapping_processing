---
title: "{{ env.SOURCE }} Dataset Update Report"
labels: data-update
---

### {{ env.SOURCE }} Dataset Update Summary

A new release of **{{ env.SOURCE }}** has been processed and verified against the Zenodo baseline.

| Metric | Value |
| :--- | :--- |
| **Added ID Pairs** | {{ env.ADDED }} |
| **Removed ID Pairs** | {{ env.REMOVED }} |
| **Total Modified Pairs** | {{ env.COUNT }} |
| **Percentage Change** | {{ env.PERCENTAGE }}% |

---

📦 **Workflow Artifacts & Run Details:** [View Workflow Run Details]({{ env.RUN_URL }})
