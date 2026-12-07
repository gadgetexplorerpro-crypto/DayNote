# DayNote Legal & Data Safety Documentation

**App Name:** DayNote – Personal Journal & Diary  
**Package ID:** `com.daynote.vkmzrq`  
**Tagline:** Your Days. Your Stories. Your Memories.

## Document Links

- [Privacy Policy](./privacy-policy.md)
- [Terms & Conditions](./terms-and-conditions.md)
- [Delete Account Instructions](./delete-account.md)
- [Delete Data Instructions](./delete-data.md)

## Google Play Console Setup Notes

After pushing this repository to GitHub (on the `main` branch):
1. Replace `YOUR_GITHUB_USERNAME/DayNote` in `app/src/main/res/values/strings.xml` (`github_docs_base_url`) with your GitHub username and repository name (or enable GitHub Pages on `/docs` and use your `https://<username>.github.io/<repo>/` URLs).
2. Paste these published URLs into Google Play Console under **App content → Privacy policy**, **Data safety**, and **Delete account URL**.
