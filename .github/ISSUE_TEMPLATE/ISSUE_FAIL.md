---
title: '{{ env.SOURCE }} mapping workflow failed'
labels: workflow failure
---

The mapping workflow for {{ env.SOURCE }} failed in the job **{{ env.JOB_NAME }}** (run started by: {{ env.EVENT }}).

The action log is available at {{ env.RUN_URL }}.

This issue is updated by every later failed run, until it is closed.
