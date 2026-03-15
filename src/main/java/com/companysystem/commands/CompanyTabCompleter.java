package com.companysystem.commands;

import com.companysystem.CompanySystem;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.List;

/**
 * Tab completer for /company command
 */
public class CompanyTabCompleter implements TabCompleter {

    private final CompanySystem plugin;

    public CompanyTabCompleter(CompanySystem plugin) {
        this.plugin = plugin;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            // Main subcommands
            List<String> subCommands = List.of(
                "create", "delete", "info", "list", "employees",
                "deposit", "withdraw", "invite", "accept", "decline",
                "leave", "fire", "role", "setrole", "invoice", "stats", "invoices", "help"
            );

            for (String cmd : subCommands) {
                if (cmd.toLowerCase().startsWith(args[0].toLowerCase())) {
                    completions.add(cmd);
                }
            }
        } else if (args.length == 2) {
            String subCommand = args[0].toLowerCase();

            switch (subCommand) {
                case "role" -> {
                    List<String> roleCommands = List.of("create", "delete", "rename", "setsalary", "list");
                    for (String cmd : roleCommands) {
                        if (cmd.toLowerCase().startsWith(args[1].toLowerCase())) {
                            completions.add(cmd);
                        }
                    }
                }
                case "delete", "info", "employees", "stats" -> {
                    // No additional args needed
                }
                default -> {
                    // For other commands that need player names or amounts, return empty
                }
            }
        }

        return completions;
    }
}
