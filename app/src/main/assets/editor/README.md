# Tudio Mobile – pacote experimental do editor

Snapshot do frontend publicado em https://cortalizando-memes.vercel.app/ em 16/12/2026.
Os arquivos HTML, CSS, export.js e Mediabunny ficam no APK. Apenas caminhos estáticos
explicitamente permitidos são interceptados; /api/auth, /api/buffer e demais APIs
continuam indo ao servidor original. Fontes, emojis e bibliotecas externas sob demanda
ainda podem exigir rede. O motor de codificação é o mesmo da versão online, portanto
o ganho de tempo de renderização depende do aparelho e deve ser medido.
A opção "Editor integrado (experimental)" permite alternar para a versão online.

Mediabunny: https://github.com/Vanilagy/mediabunny — código original e licença MPL-2.0:
https://mozilla.org/MPL/2.0/. O aviso de licença presente na biblioteca foi preservado.
