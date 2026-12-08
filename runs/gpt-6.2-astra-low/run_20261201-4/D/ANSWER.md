The port configured the counterclockwise face as its input and rejected cables on the clockwise face marked with the machine input texture.
In original_TileEntityLaunchController.java, lines 399-402 read BlockMachineMars.FACING, and lines 405-407 rotate it clockwise with func_176746_e() (rotateY()) to obtain the electric input direction.
The constructor and sided energy capability check now both use getClockWise(), the equivalent rotation for all horizontal facings in 1.20.1.
Verification was limited to source comparison; in-game charging remains untested.
