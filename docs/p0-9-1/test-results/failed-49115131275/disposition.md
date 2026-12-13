# Failed exact-source regression 49115131275

Source: `37d8eb82e63e0d80156ab12869e11a8264d9fa60`. Run: https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/49115131275.

Focused UI: 18 tests, 17 passed, 1 failure, 0 errors, 0 skipped. The full API35 suite did not start and is not counted as passed. JVM 382 passed; Python 274 passed; compilation, Debug build and Lint succeeded. This run cannot authorize signing.

Failure: `eightThemeLibraryActionsAndLargeChineseSmallScreens` at the landscape empty-state readable viewport assertion. Both portrait sizes completed all six captures. No landscape capture existed because the old assertion ran before capture. The native log shows landscape library creation immediately after the system size change. The old waiter checked only ViewModel count/loading, which does not establish completion of native layout after progress removal or configuration changes.

Fix: require settled model, adapter count, hidden progress and a laid-out non-requesting visible viewport with stable measured native dimensions across consecutive polls. Replace arbitrary theme capture sleeps with this same waiter. Keep the >24dp readable viewport assertion unchanged; capture the actual landscape UI before that assertion and include measured height/density/configuration in any failure. This is a synchronization correction, not a retry, skipped assertion or lower threshold. A fresh complete exact-source run is mandatory.

Raw append-only exported evidence ZIP SHA-256: `54aa57ea8cf2839cabfae93d0ed15a5cb3f785f724759cc6a996409569061d5f`. The export ZIP was downloaded, CRC checked and all 244 export file hashes verified. Original JUnit XML, per-test logcat, PNGs and failure output remain in the original Actions artifact and append-only evidence branch.

No signing, merge, tag or publication occurred. Approval stubs remain false.
