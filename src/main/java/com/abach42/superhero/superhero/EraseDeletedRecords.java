package com.abach42.superhero.superhero;

import org.springframework.context.annotation.Profile;
import org.springframework.shell.core.command.annotation.Command;
import org.springframework.stereotype.Component;

@Profile("!test")
@Component
public class EraseDeletedRecords {

    DatabaseCleanupService databaseCleanupService;

    public EraseDeletedRecords(DatabaseCleanupService databaseCleanupService) {
        this.databaseCleanupService = databaseCleanupService;
    }

    @Command(name = "manually-erase-marked-as-deleted",
            description = "Manually start to erase records which are marked as deleted.")
    public void manuallyEraseMarkedAsDeleted() {
        databaseCleanupService.eraseRecordsMarkedAsDeleted();
    }
}
