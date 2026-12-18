

import it.firstbuy.model.BuyRequestDto;
import it.firstbuy.okx.OkxClientLive;

public class BuyService {

    private final OkxClientLive okxClient;

    public BuyService(
            OkxClientLive okxClient) {

        this.okxClient = okxClient;
    }

    public void execute(
            BuyRequestDto request) {

        System.out.println();
        System.out.println(
                ">>> BuyService.execute()"
        );

        /*
         * Se executeOrder termina senza eccezione,
         * consideriamo l'ordine realmente eseguito.
         *
         * Se OKX rifiuta/cancella/non esegue,
         * viene lanciata un'eccezione.
         */
        okxClient.executeOrder(request);

        System.out.println(
                ">>> OKX EXECUTION SUCCESS"
        );
    }
}