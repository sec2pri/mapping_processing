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
        headless: true,
        args: ['--no-sandbox', '--disable-setuid-sandbox']
    });

    try {
        const page = await browser.newPage();
        
        // Configure Chrome DevTools Protocol to allow file downloads
        const client = await page.target().createCDPSession();
        await client.send('Page.setDownloadBehavior', {
            behavior: 'allow',
            downloadPath: outputDir
        });

        console.log("Navigating to HMDB downloads page...");
        await page.goto('https://hmdb.ca/downloads', { waitUntil: 'networkidle2', timeout: 90000 });

        console.log("Locating 'All Metabolites' XML download button...");
        const downloadBtn = await page.waitForSelector('a[href*="hmdb_metabolites.xml.zip"]', { timeout: 30000 });
        await downloadBtn.click();

        // Handle user registration modal if present
        try {
            await page.waitForSelector('input[name="email"]', { visible: true, timeout: 5000 });
            console.log("Modal detected. Submitting credentials...");
            await page.type('input[name="email"]', 'academic.user@example.edu');
            await page.select('select[name="affiliation"]', 'Academic/Non-Profit');
            await page.type('input[name="organization"]', 'Academic Research');

            const submitBtn = await page.waitForSelector('input[type="submit"], button[type="submit"]', { visible: true });
            await submitBtn.click();
        } catch (e) {
            console.log("No modal required or direct download triggered.");
        }

        console.log("Waiting for hmdb_metabolites.xml.zip to finish downloading...");
        let downloadedFile = null;
        for (let i = 0; i < 120; i++) { // Poll for up to 10 minutes
            await new Promise(resolve => setTimeout(resolve, 5000));
            const files = fs.readdirSync(outputDir);
            const zip = files.find(f => f.startsWith('hmdb_metabolites') && f.endsWith('.zip') && !f.endsWith('.crdownload'));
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
        console.error("Puppeteer HMDB Download Error:", err);
        process.exit(1);
    } finally {
        await browser.close();
    }
})();
