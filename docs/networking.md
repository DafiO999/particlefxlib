# Optional multiplayer effect playback

Register a reusable effect under your mod's ID during **common initialization**,
on both server and client. Definitions and curve/style values are server-safe:

```java
public static final ResourceLocation AURA =
    ResourceLocation.fromNamespaceAndPath("yourmod", "aura");

NetworkEffects.register(AURA, OrbEffects.orbit(0x75E9E3));
```

`NetworkEffects` is in `dev.particlefxlib.api.network`. From the **server thread**,
send a request without writing a custom packet:

```java
var playback = NetworkEffects.effect(AURA)
    .at(caster.position().add(0, 1, 0))
    .owner(caster)
    .sendToTracking(caster);

playback.id();             // Shared scene UUID on all observing clients.
playback.recipientCount(); // Number of compatible connections sent the request.
playback.stop();           // Cancels only this scene; close() is equivalent.
```

| Delivery | Recipients / default position |
| --- | --- |
| `sendToTracking(entity)` | Players tracking the entity, plus itself if it is a player; defaults to entity.position() |
| `sendToPlayer(serverPlayer)` | One player; defaults to that player's position |
| `sendToNearby(serverLevel)` | Players in this dimension within range of at(position); position is required |

`towards(position)` supplies a separate focus; default is the start position.
`strength(value)` defaults to 1 and accepts values above 0 through 3.5.
`range(blocks)` controls nearby recipients, defaults to 32, and accepts positive
values through 32. There are short forms for common cases:

```java
NetworkEffects.playToTrackingPlayers(AURA, caster);
NetworkEffects.playToPlayer(AURA, player, position);
NetworkEffects.effect(AURA).at(position).range(24).sendToNearby(level);
```

Each request carries the registered ID, dimension, start/focus, strength, scene
UUID, server start tick and optional owner UUID. The same definition must be
registered on both sides; definitions are not serialized or sent as executable
code. Registering conflicting definitions under one ID fails immediately.
Unknown IDs, wrong dimensions and expired requests do not start client scenes.

This is server-to-client, one-shot playback. It does not accept client requests
to spawn effects, synchronize gameplay, replay to future tracking players,
persist scenes, or stream emitter state. Continuous emitters remain client
handles; your gameplay code decides when to start and stop them.

Owner attribution is optional and defaults to unowned. An owner UUID selects the
observing client's existing appearance profile; profile synchronization remains
the consuming mod's choice. Delayed animation layers retain their owner.

Payload registration is optional. Clients without the negotiated channel are
skipped, so using the library locally does not force it onto a vanilla server.
Normal client particle settings, range and scene budgets still apply: receiving
a request does not guarantee visible particles. Cancellation targets the
original compatible recipients, even if they later move out of range, and does
not touch unrelated local or network scenes.
