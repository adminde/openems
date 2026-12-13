import { ChangeDetectionStrategy, Component } from "@angular/core";
import { AbstractFlatWidget } from "src/app/shared/components/flat/abstract-flat-widget";
import { Modal } from "src/app/shared/components/flat/flat";
import { ChannelAddress, CurrentData, EdgeConfig, Utils } from "src/app/shared/shared";

import { ThermalStorageModalComponent } from "./modal/modal.component";
import { SharedThermalStorage } from "./shared/shared";

@Component({
    selector: "heat-storage",
    templateUrl: "./storage.component.html",
    changeDetection: ChangeDetectionStrategy.Eager,
    standalone: false,
})
export class ThermalStorageComponent extends AbstractFlatWidget {

    protected tessComponents: EdgeConfig.Component[] = [];
    protected storageIconStyle: string | null = null;
    protected modalComponent: Modal | null = null;

    protected override afterIsInitialized(): void {
        this.modalComponent = {
            component: ThermalStorageModalComponent,
        };
    }

    protected override getChannelAddresses(): ChannelAddress[] {
        if (this.config == null) {
            return [];
        }
        this.tessComponents = SharedThermalStorage.getTessComponents(this.config);

        const channelAddresses: ChannelAddress[] = [
            new ChannelAddress("_sum", "TessSoc"),
        ];
        for (const component of this.tessComponents) {
            channelAddresses.push(
                new ChannelAddress(component.id, "Soc"),
                new ChannelAddress(component.id, "Temperature"),
            );
        }
        return channelAddresses;
    }

    protected override onCurrentData(currentData: CurrentData): void {
        const soc = currentData.allComponents["_sum/TessSoc"];
        this.storageIconStyle = "storage-" + Utils.getStorageSocSegment(soc);
    }
}
