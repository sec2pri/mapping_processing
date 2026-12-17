const puppeteer = require('puppeteer-extra');
const StealthPlugin = require('puppeteer-extra-plugin-stealth');
puppeteer.use(StealthPlugin());

const fs = require('fs');

(async () => {
    // The date of the release in this repository (date in datasources/hmdb/config).
    const baselineDate = process.env.HMDB_BASELINE_DATE || "2021-11-17";
    let detectedDate = baselineDate;
    let newReleaseFound = false;

    console.log(`Checking HMDB downloads page for releases newer than ${baselineDate}...`);

    let browser;
    try {
        browser = await puppeteer.launch({
            headless: 'new',
            args: ['--no-sandbox', '--disable-setuid-sandbox', '--disable-dev-shm-usage']
        });

        const page = await browser.newPage();
        await page.setUserAgent('Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36');

        await page.goto('https://hmdb.ca/downloads', { waitUntil: 'domcontentloaded', timeout: 30000 });
        const content = await page.content();

        const dateMatches = content.match(/[0-9]{4}-[0-9]{2}-[0-9]{2}/g);
        if (dateMatches && dateMatches.length > 0) {
            const sortedDates = dateMatches.sort().reverse();
            detectedDate = sortedDates[0];
            console.log(`Latest date found on website: ${detectedDate}`);
        }
    } catch (err) {
        console.log(`::warning::Could not read the HMDB download site (${err.message}); no new release can be reported.`);
    } finally {
        if (browser) await browser.close();
    }

    if (detectedDate > baselineDate) {
        newReleaseFound = true;
        console.log(`New release detected on HMDB website: ${detectedDate}`);
    } else {
        console.log(`No new release detected on website. Current repository dataset is up to date.`);
    }

    const githubEnv = process.env.GITHUB_ENV;
    if (githubEnv) {
        fs.appendFileSync(githubEnv, `WEBSITE_RELEASE_DATE=${detectedDate}\n`);
        fs.appendFileSync(githubEnv, `NEW_RELEASE_FOUND=${newReleaseFound}\n`);
    }
})();
