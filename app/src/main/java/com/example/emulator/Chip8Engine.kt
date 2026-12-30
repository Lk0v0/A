package com.example.emulator

import kotlin.random.Random

/**
 * Pure Kotlin native CHIP-8 Virtual Machine (64x32 monochrome matrix).
 * Zero WebView, zero WebGL, zero JavaScript — rendered straight to Compose Canvas.
 */
class Chip8Engine {
    companion object {
        const val WIDTH = 64
        const val HEIGHT = 32
        private const val MEMORY_SIZE = 4096
        private const val PROGRAM_START = 0x200
        private const val FONT_START = 0x050

        private val FONT_SET = intArrayOf(
            0xF0, 0x90, 0x90, 0x90, 0xF0, // 0
            0x20, 0x60, 0x20, 0x20, 0x70, // 1
            0xF0, 0x10, 0xF0, 0x80, 0xF0, // 2
            0xF0, 0x10, 0xF0, 0x10, 0xF0, // 3
            0x90, 0x90, 0xF0, 0x10, 0x10, // 4
            0xF0, 0x80, 0xF0, 0x10, 0xF0, // 5
            0xF0, 0x80, 0xF0, 0x90, 0xF0, // 6
            0xF0, 0x10, 0x20, 0x40, 0x40, // 7
            0xF0, 0x90, 0xF0, 0x90, 0xF0, // 8
            0xF0, 0x90, 0xF0, 0x10, 0xF0, // 9
            0xF0, 0x90, 0xF0, 0x90, 0x90, // A
            0xE0, 0x90, 0xE0, 0x90, 0xE0, // B
            0xF0, 0x80, 0x80, 0x80, 0xF0, // C
            0xE0, 0x90, 0x90, 0x90, 0xE0, // D
            0xF0, 0x80, 0xF0, 0x80, 0xF0, // E
            0xF0, 0x80, 0xF0, 0x80, 0x80  // F
        )
    }

    private val memory = IntArray(MEMORY_SIZE)
    private val v = IntArray(16)
    private val stack = IntArray(16)
    private var pc = PROGRAM_START
    private var iReg = 0
    private var sp = 0
    private var delayTimer = 0
    private var soundTimer = 0
    private var waitingForKeyRegister = -1
    private var loadedRomBytes: ByteArray = ByteArray(0)

    val display = BooleanArray(WIDTH * HEIGHT)
    val keys = BooleanArray(16)

    @Volatile
    var isBeeping: Boolean = false
        private set

    init {
        reset()
    }

    fun loadRom(bytes: ByteArray) {
        loadedRomBytes = bytes.copyOf()
        reset()
    }

    fun reset() {
        memory.fill(0)
        v.fill(0)
        stack.fill(0)
        display.fill(false)
        keys.fill(false)
        pc = PROGRAM_START
        iReg = 0
        sp = 0
        delayTimer = 0
        soundTimer = 0
        waitingForKeyRegister = -1
        isBeeping = false

        FONT_SET.forEachIndexed { idx, value ->
            memory[FONT_START + idx] = value and 0xFF
        }
        val maxLen = minOf(loadedRomBytes.size, MEMORY_SIZE - PROGRAM_START)
        for (idx in 0 until maxLen) {
            memory[PROGRAM_START + idx] = loadedRomBytes[idx].toInt() and 0xFF
        }
    }

    fun setKey(key: Int, pressed: Boolean) {
        if (key !in 0..15) return
        keys[key] = pressed
        if (pressed && waitingForKeyRegister >= 0) {
            v[waitingForKeyRegister] = key
            waitingForKeyRegister = -1
            pc = (pc + 2) and 0xFFF
        }
    }

    fun stepFrame(cycles: Int) {
        if (loadedRomBytes.isEmpty()) return
        repeat(cycles.coerceIn(1, 40)) {
            if (waitingForKeyRegister >= 0) return@repeat
            executeCycle()
        }
        if (delayTimer > 0) delayTimer--
        if (soundTimer > 0) {
            soundTimer--
            isBeeping = true
        } else {
            isBeeping = false
        }
    }

    fun snapshotDisplay(): BooleanArray = display.copyOf()

    private fun executeCycle() {
        if (pc < 0 || pc + 1 >= MEMORY_SIZE) {
            pc = PROGRAM_START
            return
        }
        val opcode = (memory[pc] shl 8) or memory[pc + 1]
        val nnn = opcode and 0x0FFF
        val nn = opcode and 0x00FF
        val n = opcode and 0x000F
        val x = (opcode and 0x0F00) shr 8
        val y = (opcode and 0x00F0) shr 4

        when (opcode and 0xF000) {
            0x0000 -> when (nn) {
                0x00E0 -> {
                    display.fill(false)
                    pc += 2
                }
                0x00EE -> {
                    if (sp > 0) {
                        sp--
                        pc = stack[sp]
                    } else {
                        pc += 2
                    }
                }
                else -> pc += 2
            }

            0x1000 -> pc = nnn

            0x2000 -> {
                if (sp < stack.size) {
                    stack[sp] = pc + 2
                    sp++
                }
                pc = nnn
            }

            0x3000 -> pc += if (v[x] == nn) 4 else 2
            0x4000 -> pc += if (v[x] != nn) 4 else 2
            0x5000 -> pc += if (v[x] == v[y]) 4 else 2
            0x6000 -> {
                v[x] = nn
                pc += 2
            }
            0x7000 -> {
                v[x] = (v[x] + nn) and 0xFF
                pc += 2
            }

            0x8000 -> {
                when (n) {
                    0x0 -> v[x] = v[y]
                    0x1 -> v[x] = v[x] or v[y]
                    0x2 -> v[x] = v[x] and v[y]
                    0x3 -> v[x] = v[x] xor v[y]
                    0x4 -> {
                        val sum = v[x] + v[y]
                        v[0xF] = if (sum > 0xFF) 1 else 0
                        v[x] = sum and 0xFF
                    }
                    0x5 -> {
                        v[0xF] = if (v[x] >= v[y]) 1 else 0
                        v[x] = (v[x] - v[y]) and 0xFF
                    }
                    0x6 -> {
                        v[0xF] = v[x] and 0x1
                        v[x] = v[x] shr 1
                    }
                    0x7 -> {
                        v[0xF] = if (v[y] >= v[x]) 1 else 0
                        v[x] = (v[y] - v[x]) and 0xFF
                    }
                    0xE -> {
                        v[0xF] = (v[x] shr 7) and 0x1
                        v[x] = (v[x] shl 1) and 0xFF
                    }
                }
                pc += 2
            }

            0x9000 -> pc += if (v[x] != v[y]) 4 else 2
            0xA000 -> {
                iReg = nnn
                pc += 2
            }
            0xB000 -> pc = (nnn + v[0]) and 0xFFF
            0xC000 -> {
                v[x] = Random.nextInt(0, 256) and nn
                pc += 2
            }
            0xD000 -> {
                val startX = v[x] % WIDTH
                val startY = v[y] % HEIGHT
                v[0xF] = 0
                for (row in 0 until n) {
                    val addr = (iReg + row) and 0xFFF
                    val spriteByte = memory[addr]
                    val py = startY + row
                    if (py >= HEIGHT) break
                    for (col in 0 until 8) {
                        val px = startX + col
                        if (px >= WIDTH) break
                        if ((spriteByte and (0x80 shr col)) != 0) {
                            val idx = py * WIDTH + px
                            if (display[idx]) {
                                v[0xF] = 1
                            }
                            display[idx] = !display[idx]
                        }
                    }
                }
                pc += 2
            }

            0xE000 -> when (nn) {
                0x9E -> pc += if (keys[v[x] and 0xF]) 4 else 2
                0xA1 -> pc += if (!keys[v[x] and 0xF]) 4 else 2
                else -> pc += 2
            }

            0xF000 -> when (nn) {
                0x07 -> {
                    v[x] = delayTimer
                    pc += 2
                }
                0x0A -> {
                    waitingForKeyRegister = x
                }
                0x15 -> {
                    delayTimer = v[x]
                    pc += 2
                }
                0x18 -> {
                    soundTimer = v[x]
                    pc += 2
                }
                0x1E -> {
                    iReg = (iReg + v[x]) and 0xFFF
                    pc += 2
                }
                0x29 -> {
                    iReg = FONT_START + ((v[x] and 0xF) * 5)
                    pc += 2
                }
                0x33 -> {
                    val value = v[x]
                    memory[iReg and 0xFFF] = value / 100
                    memory[(iReg + 1) and 0xFFF] = (value / 10) % 10
                    memory[(iReg + 2) and 0xFFF] = value % 10
                    pc += 2
                }
                0x55 -> {
                    for (idx in 0..x) {
                        memory[(iReg + idx) and 0xFFF] = v[idx]
                    }
                    pc += 2
                }
                0x65 -> {
                    for (idx in 0..x) {
                        v[idx] = memory[(iReg + idx) and 0xFFF]
                    }
                    pc += 2
                }
                else -> pc += 2
            }

            else -> pc += 2
        }
    }
}
