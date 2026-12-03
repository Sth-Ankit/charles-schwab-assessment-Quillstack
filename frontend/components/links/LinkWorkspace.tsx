"use client";

import { FormEvent, useState } from "react";
import { api, createLink, deleteLink } from "../../lib/api";
import { Link } from "../../lib/models";

type LinkWorkspaceProps = {
  token: string;
  canManage: boolean;
  links: Link[];
  onRefresh: () => void;
  onMessage: (message: string) => void;
};

export function LinkWorkspace({
  token,
  canManage,
  links,
  onRefresh,
  onMessage,
}: LinkWorkspaceProps) {
  const [targetUrl, setTargetUrl] = useState("");
  const [alias, setAlias] = useState("");

  async function submit(event: FormEvent) {
    event.preventDefault();
    onMessage("Creating short link…");
    const result = await createLink(token, targetUrl, alias);
    onMessage(result.message);
    if (result.success) {
      setTargetUrl("");
      setAlias("");
      onRefresh();
    }
  }

  return (
    <section className="page-section">
      <div className="page-title">
        <div>
          <p className="section-kicker">LINK MANAGEMENT</p>
          <h2>URL Shortener</h2>
          <p className="muted">
            Create, manage, and resolve production-safe short links.
          </p>
        </div>
        <span className="section-badge">
          {canManage ? "Requester access" : "Read-only reviewer access"}
        </span>
      </div>
      <div className="two-column">
        <CreateLinkForm
          canManage={canManage}
          targetUrl={targetUrl}
          alias={alias}
          setTargetUrl={setTargetUrl}
          setAlias={setAlias}
          submit={submit}
        />
        <LinkInventory
          token={token}
          canManage={canManage}
          links={links}
          onRefresh={onRefresh}
          onMessage={onMessage}
        />
      </div>
    </section>
  );
}

function CreateLinkForm({
  canManage,
  targetUrl,
  alias,
  setTargetUrl,
  setAlias,
  submit,
}: {
  canManage: boolean;
  targetUrl: string;
  alias: string;
  setTargetUrl: (value: string) => void;
  setAlias: (value: string) => void;
  submit: (event: FormEvent) => void;
}) {
  return (
    <form className="surface create-form" onSubmit={submit}>
      <div className="form-heading">
        <div className="form-icon">↗</div>
        <div>
          <h3>Create a short link</h3>
          <p className="muted">
            Destination URLs are checked against unsafe private networks.
          </p>
        </div>
      </div>
      <label>
        Destination URL
        <input
          required
          disabled={!canManage}
          type="url"
          value={targetUrl}
          onChange={(event) => setTargetUrl(event.target.value)}
          placeholder="https://example.com/resource"
        />
      </label>
      <label>
        Custom alias <span className="optional">Optional</span>
        <input
          disabled={!canManage}
          value={alias}
          onChange={(event) => setAlias(event.target.value)}
          placeholder="campaign-q4"
        />
      </label>
      <button className="primary-button" disabled={!canManage} type="submit">
        {canManage ? "Create short link" : "Requester access required"}
      </button>
      {!canManage && (
        <p className="permission-hint">
          Switch Acting as to <strong>Requester</strong> to create links.
        </p>
      )}
      <p className="form-footnote">
        Writes are protected with an idempotency key.
      </p>
    </form>
  );
}

function LinkInventory({
  token,
  canManage,
  links,
  onRefresh,
  onMessage,
}: {
  token: string;
  canManage: boolean;
  links: Link[];
  onRefresh: () => void;
  onMessage: (message: string) => void;
}) {
  const [deletingId, setDeletingId] = useState<string | null>(null);

  async function remove(link: Link) {
    if (
      !canManage ||
      !window.confirm(
        `Delete ${link.alias}? Existing requests will return not found.`,
      )
    )
      return;
    setDeletingId(link.id);
    const success = await deleteLink(token, link.id);
    setDeletingId(null);
    onMessage(
      success
        ? `/${link.alias} was deleted and is no longer resolvable.`
        : "Delete failed. Refresh and try again.",
    );
    if (success) onRefresh();
  }

  return (
    <div className="surface table-card">
      <div className="card-heading">
        <div>
          <h3>Link inventory</h3>
          <p className="muted">Active links and their current state.</p>
        </div>
        <span className="table-count">{links.length} links</span>
      </div>
      {links.length === 0 ? (
        <div className="empty-state">
          <strong>No links yet</strong>
          <span>Create a link to begin.</span>
        </div>
      ) : (
        <div className="data-list">
          {links.map((link) => (
            <div className="data-row" key={link.id}>
              <div className="link-symbol">↗</div>
              <div className="row-main">
                <a
                  href={`${api}/${link.alias}`}
                  target="_blank"
                  rel="noreferrer"
                >
                  <strong>
                    {api}/{link.alias}
                  </strong>
                </a>
                <span>{link.target_url}</span>
              </div>
              <span className="run-status">{link.status}</span>
              {canManage && (
                <button
                  className="delete-action"
                  disabled={deletingId === link.id}
                  onClick={() => remove(link)}
                >
                  {deletingId === link.id ? "Deleting…" : "Delete"}
                </button>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
