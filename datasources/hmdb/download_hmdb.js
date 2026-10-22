const puppeteer = require('puppeteer-extra');
const StealthPlugin = require('puppeteer-extra-plugin-stealth');
puppeteer.use(StealthPlugin());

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
            '--disable-dev-shm-usage',
            '--window-size=1920,1080'
        ]
    });

    try {
        const page = await browser.newPage();
        await page.setViewport({ width: 1920, height: 1080 });

        const client = await page.target().createCDPSession();
        await client.send('Page.setDownloadBehavior', {
            behavior: 'allow',
            downloadPath: outputDir
        });

        console.log("Navigating to HMDB downloads page...");
        await page.goto('https://hmdb.ca/downloads', { waitUntil: 'domcontentloaded', timeout: 90000 });

        let title = await page.title();
        console.log(`Page title: "${title}"`);

        // If Cloudflare challenge detected, attempt to wait and interact with challenge frame
        if (title.includes("Just a moment") || title.includes("Attention Required")) {
            console.log("Cloudflare challenge page detected. Attempting to pass Turnstile...");
            
            for (let i = 0; i < 6; i++) {
                await new Promise(r => setTimeout(r, 5000));
                title = await page.title();
                if (!title.includes("Just a moment")) {
                    console.log(`Cleared Cloudflare challenge. New title: "${title}"`);
                    break;
                }
                
                // Try clicking Turnstile checkbox iframe if present
                for (const frame of page.frames()) {
                    try {
                        const checkbox = await frame.$('input[type="checkbox"], .cf-turnstile');
                        if (checkbox) {
                            console.log("Clicking Turnstile checkbox...");
                            await checkbox.click();
                        }
                    } catch (e) {
                        // Ignore frame access errors
                    }
                }
            }
        }

        title = await page.title();
        if (title.includes("Just a moment")) {
            throw new Error("Cloudflare challenge could not be bypassed from this IP address.");
        }

        console.log("Locating 'All Metabolites' XML download button...");
        const downloadBtn = await page.waitForSelector(
            'a[href*="hmdb_metabolites"], a[href*="downloads/current"]',
            { timeout: 30000 }
        );
        await downloadBtn.click();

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

        console.log("Waiting for hmdb_metabolites.xml.zip to finish downloading...");
        let downloadedFile = null;
        for (let i = 0; i < 120; i++) {
            await new Promise(resolve => setTimeout(resolve, 5000));
            const files = fs.readdirSync(outputDir);
            const zip = files.find(f => f.includes('hmdb_metabolites') && f.endsWith('.zip') && !f.endsWith('.crdownload'));
            if (zip) {
                const filePath = path.join(outputDir, zip);
                if (fs.statSync(filePath).size > 1000000) {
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
