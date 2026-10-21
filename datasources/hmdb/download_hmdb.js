const puppeteer = require('puppeteer');
const fs = require('fs');
const path = require('path');

(async () => {
    const outputDir = path.resolve(process.argv[2] || './datasources/hmdb/data');
    if (!fs.existsSync(outputDir)) {
        fs.mkdirSync(outputDir, { recursive: true });
    }

    console.log("Launching Puppeteer browser for HMDB download...");
    const browser = await puppeteer.launch({
        headless: 'new',
        args: [
            '--no-sandbox',
            '--disable-setuid-sandbox',
            '--disable-blink-features=AutomationControlled'
        ]
    });

    try {
        const page = await browser.newPage();

        // 1. Set a standard desktop User-Agent to avoid bot blocking
        await page.setUserAgent(
            'Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36'
        );

        // 2. Configure Chrome DevTools Protocol for downloading
        const client = await page.target().createCDPSession();
        await client.send('Page.setDownloadBehavior', {
            behavior: 'allow',
            downloadPath: outputDir
        });

        console.log("Navigating to HMDB downloads page...");
        await page.goto('https://hmdb.ca/downloads', { waitUntil: 'domcontentloaded', timeout: 90000 });

        const title = await page.title();
        console.log(`Page title: "${title}"`);

        // 3. Locate the download button using flexible matching
        console.log("Locating 'All Metabolites' XML download button...");
        let downloadBtn = await page.waitForSelector(
            'a[href*="hmdb_metabolites"], a[href*="downloads/current"]',
            { timeout: 30000 }
        ).catch(() => null);

        if (!downloadBtn) {
            console.log("Selector not found directly. Attempting direct navigation to download stream...");
            await page.goto('https://hmdb.ca/system/downloads/current/hmdb_metabolites.xml.zip', { waitUntil: 'networkidle2' }).catch(() => {});
        } else {
            console.log("Found download link. Triggering download...");
            await downloadBtn.click();
        }

        // 4. Handle modal if presented
        try {
            await page.waitForSelector('input[name="email"]', { visible: true, timeout: 5000 });
            console.log("Modal detected. Submitting credentials...");
            await page.type('input[name="email"]', 'academic.user@example.edu');
            await page.select('select[name="affiliation"]', 'Academic/Non-Profit');
            await page.type('input[name="organization"]', 'Academic Research');

            const submitBtn = await page.waitForSelector('input[type="submit"], button[type="submit"]', { visible: true });
            await submitBtn.click();
        } catch (e) {
            console.log("No modal required or direct download stream initiated.");
        }

        // 5. Poll for completed file download
        console.log("Waiting for hmdb_metabolites.xml.zip to finish downloading...");
        let downloadedFile = null;
        for (let i = 0; i < 120; i++) {
            await new Promise(resolve => setTimeout(resolve, 5000));
            const files = fs.readdirSync(outputDir);
            const zip = files.find(f => f.includes('hmdb_metabolites') && f.endsWith('.zip') && !f.endsWith('.crdownload'));
            if (zip) {
                const filePath = path.join(outputDir, zip);
                const stats = fs.statSync(filePath);
                if (stats.size > 1000000) { // Verify > 1MB
                    downloadedFile = filePath;
                    break;
                }
            }
        }

        if (!downloadedFile) {
            throw new Error("Download timed out or produced an incomplete ZIP file.");
        }

        console.log(`Successfully downloaded HMDB dataset to: ${downloadedFile}`);
    } catch (err) {
        console.error("Puppeteer HMDB Download Error:", err.message);
        process.exit(1);
    } finally {
        await browser.close();
    }
})();
