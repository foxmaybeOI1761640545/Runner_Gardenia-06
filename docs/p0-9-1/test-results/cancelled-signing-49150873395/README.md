# Deliberately cancelled signed run, not an accepted candidate

Technical review reproduced a verification-only rounding mismatch on the actual newly verified waypoint longitude117.4233515. Python float formatting yields117.423351; the app original Java Locale.ROOT formatter yields117.423352. The new display-label assertion would reject the correct native UI despite exact raw coordinate readback. The run was cancelled before proceeding, approvals reclosed and full original reports retained.

The fixed-key build and temporary-key cleanup had already succeeded. Runtime acceptance was cancelled; no formal artifact, merge, tag or release was produced. The isolated candidate is not accepted.

The fix matches the application's original half-up display rounding. It changes no raw point, coordinate-entry equality, native label membership check, road/leg/distance requirement, engine, limit or existing test. A new regression executes actual unchanged PlannerDraft.Stop.coordinates() in JDK21/source17, including the observed positive boundary, negative boundaries and near zero. Source05 full382/617+historicalSkip/18/277 evidence and68actualPNGreview remain historical proof for that source; the verification fix needs a fresh full exact-source run.
