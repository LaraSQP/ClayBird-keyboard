package com.sqp.claybird.engine

import java.io.File

/** Build-time tool: args are the words text file and the output index file. */
fun main(args: Array<String>) {
    require(args.size == 2) { "usage: IndexBuilder <words-en.txt> <words-en.idx>" }
    val words = File(args[0]).readLines(Charsets.UTF_8).filter { it.isNotBlank() }
    val out = File(args[1])
    out.parentFile.mkdirs()
    out.writeBytes(WordIndex.build(words))
}
