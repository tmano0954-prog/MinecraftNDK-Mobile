package com.mcndk.mobile

sealed class ParsedCommand {
    data class InstallGradleRepo(val version: String?) : ParsedCommand()
    data class InstallEnv(val loader: String) : ParsedCommand()
    data class ImportModZip(val path: String) : ParsedCommand()
    data class RawInput(val text: String) : ParsedCommand()
    object Unknown : ParsedCommand()
}

object CommandParser {
    fun parse(raw: String): ParsedCommand {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("@/:")) {
            return ParsedCommand.RawInput(trimmed)
        }

        val args = trimmed.removePrefix("@/:").trim().split(Regex("\\s+"))
        if (args.isEmpty() || args[0].isBlank()) return ParsedCommand.Unknown

        return when (args[0]) {
            "install" -> {
                when {
                    args.size >= 3 && args[1] == "-gradle" && args[2] == "repo" -> {
                        ParsedCommand.InstallGradleRepo(args.getOrNull(3))
                    }
                    args.size >= 3 && args[1] == "-env" -> {
                        ParsedCommand.InstallEnv(args[2].lowercase())
                    }
                    else -> ParsedCommand.Unknown
                }
            }
            "import" -> {
                if (args.size >= 2) {
                    ParsedCommand.ImportModZip(args.drop(1).joinToString(" "))
                } else {
                    ParsedCommand.Unknown
                }
            }
            else -> ParsedCommand.RawInput(trimmed)
        }
    }
}
