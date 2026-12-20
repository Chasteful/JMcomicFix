<script lang="ts">
    import {listen} from "../../../integration/ws";
    import type {ClientPlayerDataEvent} from "../../../integration/events";
    import type {PlayerData} from "../../../integration/types";
    import {convertColor4b} from "../../../util/color_utils";
    import type {HudMotionGraphSettings} from "../components";

    export let settings: { [name: string]: any };

    export let width: number = 250;
    export let amplitude: number = 50;

    $: cSettings = settings as HudMotionGraphSettings;
    $: mode = cSettings.mode === "Vec3" ? "Vec3" : "Horizontal";
    let series: number[][] = [];
    let maxSpeed: number = 0.1;
    let paths: { key: string, color: number, d: string }[] = [];
    let peak: number[] = [];

    $: {
        const nextTraces = mode === "Vec3" ? [
            { key: "x", color: Number(cSettings.xColor) >>> 0 },
            { key: "y", color: Number(cSettings.yColor) >>> 0 },
            { key: "z", color: Number(cSettings.zColor) >>> 0 }
        ] : [
            { key: "horizontal", color: Number(cSettings.horizontalColor) >>> 0 }
        ];
        const transition = nextTraces.map(trace => trace.key).join();
        if (transition !== `${paths.map(trace => trace.key)}`) {
            series = [];
            maxSpeed = 0.1;
            peak = [];
            paths = nextTraces.map(trace => ({...trace, d: ""}));
        } else {
            paths = paths.map((path, axis) => ({...path, color: nextTraces[axis].color}));
        }
    }

    const sampleSpeeds = (data: PlayerData) => mode === "Vec3"
        ? [Math.abs(data.velocity.x), Math.abs(data.velocity.y), Math.abs(data.velocity.z)].map(speed => speed)
        : [data.horizontalSpeed];

    function updateGraph() {
        maxSpeed = Math.max(maxSpeed * 0.95, ...peak);

        if (series[0].length >= 2) {
            updatePaths();
        }
    }

    function updatePaths() {
        const points = paths.map((_, axis) => series[axis].map((speed, i) => ({
            x: (i / (series[0].length - 1)) * width,
            y: (1 - Math.min(speed / maxSpeed, 1)) * amplitude
        })));

        paths = paths.map((trace, axis) => {
            let d = `M ${points[axis][0].x},${points[axis][0].y}`;
            points[axis].slice(1).forEach((p, i) => {
                const prev = points[axis][i];
                const cp1 = {x: prev.x + (p.x - prev.x) * 0.5, y: prev.y};
                const cp2 = {x: prev.x + (p.x - prev.x) * 0.5, y: p.y};
                d += ` C ${cp1.x},${cp1.y} ${cp2.x},${cp2.y} ${p.x},${p.y}`;
            });

            return {...trace, d};
        });
    }

    listen("clientPlayerData", ((event: ClientPlayerDataEvent) => {
        const speeds = sampleSpeeds(event.playerData);
        series = speeds.map((speed, axis) => [...(series[axis] ?? []), speed].slice(-100));
        peak = speeds.map((speed, axis) => Math.max(peak[axis] ?? 0, speed));
        updateGraph();
    }));
</script>

<div class="graph-container" style="transform: scale({settings.scale});">
    <svg
            class="motion-graph"
            width={width}
            height={amplitude}
            viewBox="0 0 {width} {amplitude}"
            preserveAspectRatio="none"
    >

        <defs>
            <linearGradient id="fade-gradient" x1="0%" x2="100%" y1="0%" y2="0%">
                <stop offset="0%" stop-color="white" stop-opacity="0"/>
                <stop offset="10%" stop-color="white" stop-opacity="1"/>
                <stop offset="90%" stop-color="white" stop-opacity="1"/>
                <stop offset="100%" stop-color="white" stop-opacity="0"/>
            </linearGradient>
            <mask id="fade-mask" maskUnits="userSpaceOnUse" x="0" y="0" width={width} height={amplitude}>
                <rect fill="url(#fade-gradient)" height={amplitude} width={width} x="0" y="0"/>
            </mask>
            {#each paths as {key, color}}
                {@const rgb = convertColor4b(color).rgb.split(', ').map(channel => Number(channel) / 255)}
                <filter id="glow-{key}" x="-10%" y="-50%" width="120%" height="200%">
                    <feGaussianBlur stdDeviation="2.5" result="glow"/>
                    <feColorMatrix in="glow" type="matrix" values="0 0 0 0 {rgb[0]} 0 0 0 0 {rgb[1]} 0 0 0 0 {rgb[2]} 0 0 0 0.7 0"/>
                    <feMerge>
                        <feMergeNode/>
                        <feMergeNode in="SourceGraphic"/>
                    </feMerge>
                </filter>
            {/each}
        </defs>

        {#each paths as {key, color, d}}
            {@const rgb = convertColor4b(color).rgb}
            <g filter="url(#glow-{key})">
                <g mask="url(#fade-mask)">
                    <path class="base-path" style="stroke: rgba({rgb}, 0.6)" d={d}/>
                    <path class="highlight-path" style="stroke: rgba({rgb}, 1)" d={d}/>
                </g>
            </g>
        {/each}
    </svg>
</div>

<style>
    .graph-container {
        display: flex;
        flex-direction: column;
        left: 50%;
        transform: translateX(-50%);
        pointer-events: none;
    }

    .base-path {
        fill: none;
        stroke-width: 4;
        stroke-linecap: round;
    }

    .highlight-path {
        fill: none;
        stroke-width: 2;
        stroke-linecap: round;
    }
</style>
