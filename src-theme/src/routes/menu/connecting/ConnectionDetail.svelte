<script lang="ts">
    import type {ConnectionDetailsEvent} from "../../../integration/events";
    import {listen} from "../../../integration/ws";
    import {fade} from "svelte/transition";
    import type {ConnectionDetails} from "../../../integration/types";
    import {onMount} from "svelte";
    import {getConnectionDetails} from "../../../integration/rest";

    type Role = "client" | "country" | "punctuation" | "spacer" | "socket-proxy" | "socket-direct" | "server";

    interface Part {
        text: string;
        role: Role;
    }

    let details: ConnectionDetails | null = $state(null);
    const parts = $derived(details ? sentence(details) : []);

    function sentence({remoteAddress, serverAddress, proxy}: ConnectionDetails & { country?: string | null }): Part[] {
        const list: Part[] = [
            {text: "Client", role: "client"}
        ];

        list.push(
            {text: " ⟺ ", role: "spacer"},
            {text: remoteAddress, role: proxy ? "socket-proxy" : "socket-direct"},
            {text: " ⟺ ", role: "spacer"},
            {text: serverAddress, role: "server"}
        );

        return list;
    }

    listen("connectionDetails", (event: ConnectionDetailsEvent) => {
        details = event.details;
    });

    onMount(async () => {
        const current = await getConnectionDetails();
        // An event received while fetching is newer
        details ??= current;
    });
</script>

<div class="connection-details" transition:fade={{duration: 600}}>
    {#if details}
        <div class="line">
            {#each parts as part}
                <span class={part.role}>{part.text}</span>
            {/each}
        </div>
    {/if}
</div>

<style lang="scss">
  $mc-blue: #5555FF;
  $mc-dark-gray: #555555;
  $mc-gold: #FFAA00;
  $mc-red: #FF5555;
  $mc-green: #55FF55;

  .connection-details {
    position: fixed;
    left: 50%;
    top: 50%;
    -webkit-font-smoothing: none;
    -moz-osx-font-smoothing: grayscale;
    transform: translate(-50%, -50%);
    display: flex;
    font-family: 'Minecraftia', serif;
    font-size: 24px;
    flex-direction: column;
    align-items: center;
    text-align: center;
    white-space: pre;
    width: 100%;
    gap: 6px;
    z-index: 1000;
    image-rendering: pixelated;
    text-shadow: 2px 2px #000A;
  }

  .line {
    display: inline-flex;
    align-items: baseline;
    justify-content: center;
    white-space: pre;
  }

  .client,
  .country {
    color: $mc-blue;
  }

  .punctuation,
  .spacer {
    color: $mc-dark-gray;
  }

  .socket-proxy {
    color: $mc-red;
  }

  .socket-direct {
    color: $mc-gold;
  }

  .server {
    color: $mc-green;
  }

  @media screen and (max-width: 1600px) {
    .connection-details {
      transform: translate(-50%, -50%) scale(0.9);
    }
  }

  @media screen and (max-width: 1366px) {
    .connection-details {
      transform: translate(-50%, -50%) scale(0.8);
    }
  }

  @media screen and (max-width: 1200px) {
    .connection-details {
      transform: translate(-50%, -50%) scale(0.7);
    }
  }

  @media screen and (max-height: 1100px) {
    .connection-details {
      transform: translate(-50%, -50%) scale(0.6);
    }
  }

  @media screen and (max-height: 700px) {
    .connection-details {
      transform: translate(-50%, -50%) scale(0.5);
    }
  }
</style>
