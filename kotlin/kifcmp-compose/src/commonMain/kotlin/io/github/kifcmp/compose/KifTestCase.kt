package io.github.kifcmp.compose

/**
 * Base class for UI tests in `commonTest`.
 *
 * On Android it is annotated with `@RunWith(AndroidJUnit4::class)`: the same class runs as a local
 * test under Robolectric (when Robolectric is on the unit test classpath) and as an instrumented
 * test on a device. On iOS it adds nothing.
 */
public expect abstract class KifTestCase()
