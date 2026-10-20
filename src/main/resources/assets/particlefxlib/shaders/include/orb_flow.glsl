// Shared rounded density for wand currents, native particles and tracked spells.
struct OrbFlow {
    float core;
    vec2 streams;
    vec2 gradient;
    float density;
};

vec3 orb_rotate_y(vec3 p, float angle) {
    float c = cos(angle), s = sin(angle);
    return vec3(c*p.x+s*p.z, p.y, -s*p.x+c*p.z);
}
vec3 orb_rotate_z(vec3 p, float angle) {
    float c = cos(angle), s = sin(angle);
    return vec3(c*p.x-s*p.y, s*p.x+c*p.y, p.z);
}

OrbFlow orb_flow(vec2 p, float time, float precession, float amount) {
    float breath = 1.35 + 0.035*sin(time*0.5);
    float core = exp(-2.2*dot(p,p)/(breath*breath));
    vec2 streams = vec2(0.0);
    vec2 gradient = -4.4*p*core/(breath*breath);
    for (int strand=0; strand<2; strand++) {
        float side = float(strand)*3.1415926536;
        for (int section=0; section<3; section++) {
            float tail = float(section)*0.48;
            vec3 center = vec3((1.0+0.65*amount)*sin(time+side-tail),
                0.38*cos(time*0.5+side+tail), 0.55*sin(time+side+tail));
            center = orb_rotate_z(orb_rotate_y(center,precession+side*0.25),strand==0 ? 0.55 : -0.65);
            vec2 delta = p-center.xy;
            float size = 0.52+0.07*cos(time+side-tail);
            float lobe = 0.62*amount*exp(-2.2*dot(delta,delta)/(size*size));
            if (strand==0) streams.x+=lobe; else streams.y+=lobe;
            gradient-=4.4*delta*lobe/(size*size);
        }
    }
    return OrbFlow(core,streams,gradient,core+streams.x+streams.y);
}

float orb_opacity(OrbFlow flow) { return smoothstep(0.025,0.90,flow.density); }
float orb_profile(OrbFlow flow) { return min(1.23,sqrt(max(0.0,-log(min(flow.density,1.0)))/2.2))*0.40; }

vec3 orb_flow_color(vec3 milk, vec3 tint, OrbFlow flow) {
    float opacity = orb_opacity(flow);
    float current = (flow.streams.x+flow.streams.y)/max(0.001,flow.density);
    float colorAmount = mix(0.18+0.82*(1.0-opacity),0.78,min(1.0,current*1.45));
    colorAmount = mix(colorAmount,0.18,smoothstep(0.55,0.98,flow.core));
    vec3 normal = normalize(vec3(-flow.gradient*0.24,1.0));
    float sheen = pow(max(0.0,dot(normal,normalize(vec3(-0.4,0.6,1.0)))),10.0);
    vec3 color = mix(milk,vec3(1.0),0.18)*mix(vec3(1.0),tint,colorAmount);
    return mix(color,vec3(1.0),sheen*0.08);
}
