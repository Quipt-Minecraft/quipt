
Registries
- created `Registry.create(String id)` method that uses the `defaultSupplier` to create a new instance.

Fabric
- Fixed initialization

Paper
- Add `paperweight` dependency

Build Script
- Updated Fabric API dependency
- Updated JAVA version

Paper Structure Assembler
- Created static class
- `generate` method generates a plan, `render` provides a link to view the proposed structure in your browser. `place` places the structure in the world.
- `place` removes jigsaws and replaces them with their `final_state`

Bot
- Updated JDA `5.0.1` -> `6.7.0`