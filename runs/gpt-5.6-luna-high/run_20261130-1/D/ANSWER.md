The bug was that the port configured the Launch Controller's energy input on the counter-clockwise side with `getCounterClockWise()`, so a cable on the original machine-input face could not receive the energy capability.
Original lines 405-406 show `getElectricInputDirection()` returning `byIndex().func_176746_e()`, and the task maps `func_176746_e()` to 1.20.1 `Direction.getClockWise()`.
I changed both the energy-side configuration and the side-specific capability check in `LaunchControllerBlockEntity.java` to use `getClockWise()`, keeping the configured input face and exposed capability aligned.
No Gradle command, compilation, or test was run, as required.
