# GitHub APK build

Upload the extracted files to the root of a private repository, including the hidden `.github` folder. If browser upload omits it, create `.github/workflows/build-apk.yml` manually using the included file. Commit to the default branch.

Settings > Secrets and variables > Actions > New repository secret: `DEVELOPER_PASSWORD` (12–128 characters).

Actions > Build Android APK > Run workflow. Download Aurevix-Fashion-POS-APK from the successful run's Artifacts. Extract app-debug.apk.

Debug testing only. Use persistent release signing for distribution and upgrades. No cloud database required. GitHub build has not been executed here.

## Build fix
This full source archive includes the Java settings getter/setter fix and explicit Android SDK setup. Use only .github/workflows/build-apk.yml; remove any obsolete android.yml workflow after confirming it is redundant. Keep DEVELOPER_PASSWORD in repository Actions secrets. For existing repositories, finish or abort any pending merge and pull before copying files into the working tree. Do not replace the .git directory. APK compilation has not been verified in this environment.
