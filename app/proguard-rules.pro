# Local Call Blocker — release ProGuard/R8 rules.
# Kept minimal; expanded as modules add reflective code
# (Room, kotlinx.serialization, Hilt generally ship their own consumer rules).

# kotlinx.serialization: keep @Serializable metadata (consumer rules usually
# cover this, but we keep serializer companions defensively).
-keepclassmembers class **$$serializer { *; }
