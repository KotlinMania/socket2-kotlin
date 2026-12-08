package io.github.kotlinmania.socket2

import io.github.kotlinmania.socket2.sys.windows.CInt

public fun fromCInt(d: Domain): CInt = d.value

public fun fromCInt(t: Type): CInt = t.value

public fun fromCInt(p: Protocol): CInt = p.value
