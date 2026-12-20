<script lang="ts">
    import {listen} from "../../../integration/ws";
    import type {ClientPlayerDataEvent} from "../../../integration/events";
    import type {ClientInfo, PlayerData} from "../../../integration/types";
    import {expoInOut} from 'svelte/easing';
    import {getClientInfo} from "../../../integration/rest";
    import {onMount} from "svelte";
    import {fly} from "svelte/transition"

    export let settings: { [name: string]: any };

    let clientInfo: ClientInfo | null = null;
    let playerData: PlayerData | null

    function roundToDecimal(value: number, decimal: number) {
        const rounded = Math.round(value * Math.pow(10, decimal)) / Math.pow(10, decimal);
        return rounded.toFixed(decimal);
    }

    async function updateClientInfo() {
        clientInfo = await getClientInfo();
    }

    listen("clientPlayerData", ((event: ClientPlayerDataEvent) => {
        playerData = event.playerData;
    }));


    onMount(async () => {
        await updateClientInfo();
        setInterval(async () => {
            await updateClientInfo();
        }, 1000);
    });

</script>

<div class="stats-container" style="transform: scale({settings.scale});"
     transition:fly={{duration: 700, x: -50, easing: expoInOut}}>
    {#if clientInfo && settings?.fps}
        <div class="stat">
            <span class="label">FPS:&nbsp;</span>
            <span class="value">{clientInfo.fps}</span>
        </div>
    {/if}
    {#if playerData}
        {@const bpsValue = roundToDecimal(playerData.blocksPerSecond, 2).toString().padStart(6, " ")}

        {#if settings?.bps}
            <div class="stat">
                <span class="label">BPS:&nbsp;</span>
                <span class="value">{bpsValue}</span>
            </div>
        {/if}
        {@const x = (playerData.position.x).toFixed(1)}
        {@const y = (playerData.position.y).toFixed(1)}
        {@const z = (playerData.position.z).toFixed(1)}

        {#if settings?.xyz}
            <div class="stat">
                <span class="label">XYZ:&nbsp;</span>
                <span class="value">{x}, {y}, {z}</span>
            </div>
        {/if}
    {/if}
</div>

<style lang="scss">
  @use "../../../colors.scss" as *;

  .stats-container {
    display: inline-flex;
    flex-direction: column;
    gap: 4px;
    min-width: max-content;
    font-family: 'Alibaba', sans-serif;
  }

  .stat {
    display: flex;
    align-items: center;
    gap: 6px;
    white-space: nowrap;
  }

  .value, .label {
    font-size: 20px;
    text-align: right;
    color: #CCCCCC;
    opacity: 0.85;
    text-shadow: 0 0 3px rgba(204, 204, 204, 0.9);
    -webkit-font-smoothing: antialiased;
    -moz-osx-font-smoothing: grayscale;
    filter: drop-shadow(0 2px 10px rgba(255, 255, 255, 0.3));
  }

  .value {
    position: relative;

    &::after {
      content: attr(data-value);
      position: absolute;
      top: 0;
      left: 0;
      color: transparent;
      text-shadow: 0 0 3px rgba(204, 204, 204, 0.9);
      z-index: -1;
    }
  }
</style>
