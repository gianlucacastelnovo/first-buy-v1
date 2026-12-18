Crypto Spike Bot - 100 configurazioni SIM-01..SIM-100

- config-01.yaml è la baseline originale con portfolio allocation.pct=2.5.
- config-02..config-100 esplorano combinazioni diverse dei parametri richiesti.
- Spike distribuito su 0.1, 0.2, 0.3, 0.4 e 0.5 con maggiore frequenza 0.2/0.3/0.4.
- Windows variate tra 60s e 360s.
- Cooldown variato tra 20s e 60s.
- Increment 1 o 2, con prevalenza di 2.
- Min pressure 10..60 con ampia varietà.
- Min volume 100..200, distribuzione bilanciata su 100, 150 e 200.
- Max spread spike filter 0.1..0.5.
- Cooldown mode distribuite tra le modalità enum, con prevalenza delle modalità non STRICT.
- Delta factor 1.1..1.5, inclusi 1.3 e 1.4.
- BUY spike count 2..6; BUY min pressure 10..60; BUY max spread 0.1..0.6.
- Symbols, Telegram, debug, roll, XLSX, override UNI, portfolio cash/allocation, BUY min_vol_usd=1000 e SELL stop/take profit restano invariati.
- Token Telegram sostituito con ${TELEGRAM_BOT_TOKEN}; impostare localmente il token o il supporto env nel loader.
- Consultare Matrice_configurazioni_100.xlsx per il confronto dei parametri.
