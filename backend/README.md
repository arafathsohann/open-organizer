# Open Organizer server (optional)

The app works without this. A server adds translation and shared sorting lists.

## Run it

On a machine with Docker, with a domain pointing at it and ports 80 and 443 open:

```sh
cp /dev/null .env
echo "OO_API_KEY=$(openssl rand -hex 24)" >> .env
echo "DOMAIN=sms.example.com" >> .env
echo "LANGUAGES=en,bn,hi" >> .env
docker compose up -d --build
```

In the app: menu, **My server**, enter `https://sms.example.com` and the key.
The first start downloads the translation models, so translation takes a few minutes to work.

To try it without Docker (debug app builds accept plain http):

```sh
pip install -r requirements.txt
OO_API_KEY=some-long-random-key uvicorn server:app --host 0.0.0.0
```

## Build the sorting lists

```sh
docker compose exec api python train.py --show   # check what the app sent
docker compose exec api python train.py          # build from that feedback
```

Then in the app: **My server**, **Update lists**.

To add labelled data, copy the files in (`docker compose cp labels.csv api:/app/data/`)
and pass `--csv data/labels.csv`.

| Data | Format | Notes |
|------|--------|-------|
| Your own labels | `folder,sender,text` | The best source: your country, your banks, your language |
| Sender list | `sender,folder` | Business sender names you know, for example `GPOFFER,PROMOTIONS` |
| [UCI SMS Spam Collection](https://archive.ics.uci.edu/dataset/228/sms+spam+collection) | `--uci` | English spam and ham, CC BY 4.0, older UK and Singapore messages |

Folders are `PERSONAL`, `TRANSACTIONS`, `PROMOTIONS` and `SPAM`. Only use data you are
allowed to use, and never data taken from Microsoft SMS Organizer.

The app already counts `app/src/main/assets/organizer_seed.csv`. A downloaded list adds
to it.

## What is stored

`/feedback` keeps the sender name, the message text with numbers and links removed, and
the folder. Names inside the text are not removed, so protect the server and its backups.
Sender phone numbers are stored in feedback but never put into the shared sender list.

## Tests

```sh
pip install pytest
pytest
```
