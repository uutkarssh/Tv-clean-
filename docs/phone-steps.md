# How to publish from your phone (no computer needed)

The GitHub token never arrived in the chat, so the last step could not be done from the sandbox.
Everything else is ready. Two ways to finish:

## A. If you can create a token (5 minutes)
1. GitHub -> Settings -> Developer settings -> Personal access tokens -> Fine-grained tokens ->
   Generate. Repository access: only `uutkarssh/Tv-clean-`. Permissions: Contents (read/write),
   Actions (read/write), Workflows (read/write).
2. Send me the token in the next message. I will push the repository, add the signing secrets,
   run the build and publish the release.

## B. Fully from your phone
1. Install the GitHub app (or use github.com in the browser) and sign in.
2. Create an empty repository `Tv-clean-` (no README) if it does not exist yet.
3. Upload the repository: unzip `Tv-clean-repo.tar.gz` on the phone (any file manager can),
   then in the GitHub app create the files... (a lot of files, so the better way:)
   - In Termux (free in F-Droid): `pkg install git tar openssh && tar xzf Tv-clean-repo.tar.gz &&
     cd Tv-clean- && git init && git add -A && git commit -m "Tv-clean" &&
     git remote add origin https://github.com/uutkarssh/Tv-clean-.git && git push -u origin main`
4. Add the four secrets from download/keystore/README.txt (GitHub app: the repository ->
    Settings -> Secrets -> Actions).
5. In the repository -> Actions tab -> "Build APK" -> Run workflow (or push a tag `v0.5.1`).
   When it turns green, the release with the APK appears under Releases.
