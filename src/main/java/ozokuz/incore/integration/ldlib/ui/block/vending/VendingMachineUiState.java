package ozokuz.incore.integration.ldlib.ui.block.vending;

import java.util.HashMap;
import java.util.Map;
import org.jetbrains.annotations.Nullable;
import ozokuz.incore.features.vendingmachine.VendingMachineService;

final class VendingMachineUiState {
    private final Map<String, Integer> quantities = new HashMap<>();
    private int page;
    private @Nullable String modalOfferId;

    int page() {
        return page;
    }

    void previousPage() {
        page = Math.max(0, page - 1);
    }

    void nextPage(int maxPages) {
        page = Math.min(Math.max(0, maxPages - 1), page + 1);
    }

    void reconcile(VendingMachineService.VendingMachineScreenData data) {
        quantities.keySet().removeIf(id -> data.offers().stream().noneMatch(offer -> offer.id().equals(id)));
        for (VendingMachineService.VendingMachineOfferView offer : data.offers()) {
            int max = Math.max(0, offer.stockRemaining());
            if (max <= 0) {
                quantities.put(offer.id(), 0);
                continue;
            }
            quantities.put(offer.id(), Math.clamp(quantities.getOrDefault(offer.id(), 1), 1, max));
        }
        page = Math.clamp(page, 0, Math.max(0, maxPages(data) - 1));
        if (modalOfferId != null && data.offers().stream().noneMatch(offer -> offer.id().equals(modalOfferId))) {
            modalOfferId = null;
        }
    }

    int quantity(VendingMachineService.VendingMachineOfferView offer) {
        int max = Math.max(0, offer.stockRemaining());
        if (max <= 0) {
            quantities.put(offer.id(), 0);
            return 0;
        }
        int quantity = Math.clamp(quantities.getOrDefault(offer.id(), 1), 1, max);
        quantities.put(offer.id(), quantity);
        return quantity;
    }

    void adjustQuantity(VendingMachineService.VendingMachineOfferView offer, int delta) {
        int max = Math.max(0, offer.stockRemaining());
        if (max <= 0) {
            quantities.put(offer.id(), 0);
            return;
        }
        quantities.put(offer.id(), Math.clamp(quantity(offer) + delta, 1, max));
    }

    int maxPages(VendingMachineService.VendingMachineScreenData data) {
        return Math.max(1, (int) Math.ceil(data.offers().size() / (double) VendingMachineUiSupport.ROWS_PER_PAGE));
    }

    boolean modalOpen() {
        return modalOfferId != null;
    }

    void openModal(VendingMachineService.VendingMachineOfferView offer) {
        modalOfferId = offer.id();
    }

    void closeModal() {
        modalOfferId = null;
    }

    @Nullable VendingMachineService.VendingMachineOfferView modalOffer(VendingMachineService.VendingMachineScreenData data) {
        if (modalOfferId == null) {
            return null;
        }
        return data.offers().stream()
                .filter(offer -> offer.id().equals(modalOfferId))
                .findFirst()
                .orElse(null);
    }
}
