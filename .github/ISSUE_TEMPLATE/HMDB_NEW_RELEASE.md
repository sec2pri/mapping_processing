---
title: "New HMDB release on the download site ({{ env.WEBSITE_RELEASE_DATE }})"
labels: hmdb, new-release-available
---

### A new HMDB release was found on the download site

| | Date |
| :--- | :--- |
| **Newest date on https://hmdb.ca/downloads** | {{ env.WEBSITE_RELEASE_DATE }} |
| **Release in this repository** (`datasources/hmdb/config`) | {{ env.CONFIG_RELEASE }} ({{ env.CONFIG_DATE }}) |

⚠️ **This release has not been processed, and it will not be processed automatically.** HMDB downloads need a subscription, so the HMDB workflow only builds the copy on Google Drive (or a local copy). The scheduled runs only check the download site, and they keep updating this issue until the repository is updated.

**To process the new release:**

1. Download the metabolite XML archive (`hmdb_metabolites.zip`) from https://hmdb.ca/downloads.
2. Provide the archive in one of these ways:
   - **GitHub Actions:** upload the archive to Google Drive in place of the current file. If its file ID changes, update the `HMDB_GDRIVE_FILE_ID` repository secret.
   - **Locally:** save it as `datasources/hmdb/data/hmdb_metabolites.zip`, then run `bash scripts/run_mappings.sh hmdb`.
3. Set `release` and `date` in `datasources/hmdb/config` to the new release. The release check compares the download site with this date, so this step also stops this issue from being updated.
4. Push the change. A push that changes `datasources/hmdb/` starts the HMDB workflow, which builds and checks the new copy. You can also start the workflow by hand (**Actions → Check and test HMDB updates → Run workflow**).
5. Close this issue.

📦 **Run that found the release:** [View workflow run]({{ env.RUN_URL }})
