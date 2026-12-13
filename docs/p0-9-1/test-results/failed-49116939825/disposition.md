# Failed exact-source regression 49116939825: real landscape viewport defect

Source: `068faf35cf2b131f2183a47fb1787e7400df2490`. Run: https://github.com/foxmaybeOI1761640545/Runner_Gardenia-06/actions/runs/49116939825.

Focused UI: 18 tests, 18 executed, 17 passed, 1 failure, 0 errors, 0 skipped. Full API35 did not execute and is not counted as passed. JVM 382 and Python 274 passed; Lint 0 Error/Fatal, 1219 Warnings and 191 Hints retained. No signing, merge, Tag or publication.

The previous synchronization hypothesis was insufficient. After the stronger model/adapter/progress/layout wait, the unchanged >24dp assertion still failed. Actual measured empty viewport was **62px** at density **3.0** (20.67dp), `shown=true`, zh-CN, font scale 1.3, 640x320dp landscape. The actual PNG below visibly shows the guidance clipped to a thin scroll viewport. The system bottom inset consumes 48dp that was absent from an earlier accepted capture. This is a real product layout issue, not a missing screenshot or an assertion to relax.

![Actual failing native layout](p091-zh-large-1920x960-library.png)

Fix: add a native `layout-land/p08_route_library.xml` with both independent fixed actions side by side. Keep create as the primary themed button, GPX import as a separate secondary button, both >=48dp and with localized accessibility descriptions. Toolbar, status, list/empty-state and every binding ID remain. Portrait retains the requested stacked actions. The landscape footer saves one full button row while respecting real system bar insets; no global theme/insets or business code changes. The original >24dp and button size/non-overlap assertions remain and a fresh complete source run is mandatory.

`p091_preserve.py` adds only this exact allowed route-library UI layout path. All engine/resource-limit, original assertions and historical evidence protections remain. Actual native XML and PNG bytes, original JUnit failure and independent counts are retained here. Full raw reports remain in the original Actions artifact and append-only evidence branch.

Original Actions Artifact ID: `16678086067`; metadata digest: `90bb646221bce19672d2dc393f4546b1ec3fa90020240a2f9b28b81087a04fca`; 37613911 bytes. Separately downloaded export ZIP: 25232315 bytes, SHA-256 `0cd713c6dc39085d778e2ce712ce42ad4f8a1e04ad39a38859587d533df43d0b`; CRC and all 246 exported file hashes verified. The original artifact and filtered export are distinct archives.

The same measured 48dp system bottom inset also reduces the landscape planner map: 320dp height - 24dp status bar - 48dp bottom inset - the original 88dp toolbar = 160dp, exactly the existing test's rejected boundary. Use a compact 56dp native toolbar only in the landscape planner resource, retaining all theme colors, title/navigation/menu and portrait dimensions. This provides 192dp of real map height without changing the >160dp assertion or removing system inset handling. Commit 703550ec was superseded before acceptance; only the complete follow-up run can authorize signing.
