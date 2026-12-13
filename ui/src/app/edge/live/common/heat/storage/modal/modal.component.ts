import { ChangeDetectionStrategy, Component } from "@angular/core";
import { AbstractModal } from "src/app/shared/components/modal/abstractModal";
import { DataService } from "src/app/shared/components/shared/dataservice";
import { ChannelAddress, EdgeConfig } from "src/app/shared/shared";

import { LiveDataService } from "../../../../livedataservice";
import { SharedThermalStorage } from "../shared/shared";

@Component({
    templateUrl: "./modal.component.html",
    styleUrls: ["./modal.component.scss"],
    changeDetection: ChangeDetectionStrategy.Eager,
    standalone: false,
    providers: [
        { provide: DataService, useClass: LiveDataService },
    ],
})
export class ThermalStorageModalComponent extends AbstractModal {

    protected tessComponents: EdgeConfig.Component[] = [];

    protected override getChannelAddresses(): ChannelAddress[] {
        if (this.config == null) {
            return [];
        }
        this.tessComponents = SharedThermalStorage.getTessComponents(this.config);

        const channelAddresses: ChannelAddress[] = [];
        for (const component of this.tessComponents) {
            channelAddresses.push(
                new ChannelAddress(component.id, "Soc"),
                new ChannelAddress(component.id, "Temperature"),
                new ChannelAddress(component.id, "MinTemperature"),
                new ChannelAddress(component.id, "TargetTemperature"),
            );
        }
        return channelAddresses;
    }
}
